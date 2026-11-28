package com.hemotrack.backend.requisicao.negocio.dominio;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.hibernate.annotations.CreationTimestamp;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity 
@Table(name = "requisicoes")
public class Requisicao {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @NotNull 
    private Long hospitalId;

    @NotNull 
    private  TipoHemocomponente tipo;
    
    @NotNull 
    private TipoABO abo;

    @NotNull 
    private FatorRh rh;

    @Column(name = "volume_ml", nullable = false)
    private double volumeMl;

    @NotNull 
    private Prioridade prioridade;
    
    @Nullable 
    private String observacoes;

    @Nullable  
    private StatusRequisicao status = StatusRequisicao.ABERTA;

    @Nullable 
    private String motivoRecusa; // preenchido no quando status == RECUSADA

    @Nullable
    private Long hemocentroId; // preenchido quando um hemocentro aceita a requisição

    @Nullable
    private Instant dataEnvio; // HU08: quando o hemocentro despachou o lote (EM_TRANSITO)

    @Nullable
    private Instant dataEntrega; // HU08: quando o hospital confirmou o recebimento (ATENDIDA)


    // Construtores
    public Requisicao() {  }

    public Requisicao(Long id, Instant dataCriacao, Long hospitalId, TipoHemocomponente tipo, TipoABO abo, FatorRh rh, double volumeMl, Prioridade prioridade) {
        this.id = id;
        this.dataCriacao = dataCriacao;
        this.hospitalId = hospitalId;
        this.tipo = tipo;
        this.abo = abo;
        this.rh = rh;
        this.volumeMl = volumeMl;
        this.prioridade = prioridade;
    }

        // construtor de dominio: a requisicao nasce ABERTA a partir do pedido do hospital.
    // I1 (volume maior que zero) ja e garantida pelo objeto de valor Volume dentro do pedido.
    public Requisicao(Long hospitalId, PedidoDeHemocomponente pedido, Prioridade prioridade, String observacoes) {
        this.hospitalId = Objects.requireNonNull(hospitalId, "Hospital é obrigatório");
        Objects.requireNonNull(pedido, "Pedido é obrigatório");
        this.prioridade = Objects.requireNonNull(prioridade, "Prioridade é obrigatória");
        this.tipo = pedido.tipo();
        this.abo = pedido.tipoSanguineo().abo();
        this.rh = pedido.tipoSanguineo().rh();
        this.volumeMl = pedido.volume().mililitros();
        this.observacoes = observacoes;
        this.status = StatusRequisicao.ABERTA;
    }

        // ---------- comportamento da raiz ----------

    // o pedido como objeto de valor (as colunas tipo, abo, rh e volume_ml continuam as mesmas no banco)
    public PedidoDeHemocomponente pedido() {
        return new PedidoDeHemocomponente(tipo, new TipoSanguineo(abo, rh), new Volume(volumeMl));
    }

    // I2: ABERTA -> ACEITA
    public void aceitar(Long hemocentroId) {
        exigirStatus(StatusRequisicao.ABERTA, "Requisição não está aberta");
        this.hemocentroId = Objects.requireNonNull(hemocentroId, "Hemocentro é obrigatório");
        this.status = StatusRequisicao.ACEITA;
    }

    // I2: ABERTA -> RECUSADA; I3: sempre com motivo.
    // o status e conferido antes do motivo (nao aberta + sem motivo responde 409, como antes).
    public void recusar(String motivo) {
        exigirStatus(StatusRequisicao.ABERTA, "Requisição não está aberta");
        MotivoRecusa motivoRecusa = new MotivoRecusa(motivo);
        this.motivoRecusa = motivoRecusa.texto();
        this.status = StatusRequisicao.RECUSADA;
    }

    // I4: so requisicao ABERTA pode ser alterada
    public void alterarPrioridade(Prioridade novaPrioridade) {
        exigirStatus(StatusRequisicao.ABERTA, "Requisição não está aberta");
        this.prioridade = Objects.requireNonNull(novaPrioridade, "Prioridade é obrigatória");
    }

    // I2: de ABERTA, ACEITA ou ALOCADA pode ir a CANCELADA
    public void cancelar() {
        boolean podeCancelar = status == StatusRequisicao.ABERTA
            || status == StatusRequisicao.ACEITA
            || status == StatusRequisicao.ALOCADA;
        if (!podeCancelar) {
            throw ConflitoException.transicaoInvalida("Requisição não pode ser cancelada (está " + status + ")");
        }
        this.status = StatusRequisicao.CANCELADA;
    }

    // I5: so ACEITA, com bolsas do hemocentro que aceitou.
    // I6: toda bolsa do tipo pedido, compativel em ABO/Rh e nao vencida hoje.
    // I7: a soma dos volumes cobre o pedido.
    // Tudo ou nada: confere todas as bolsas antes de mudar o status.
    // "Bolsa livre" e regra do Estoque, que grava a reserva depois.
    public void alocar(List<BolsaReservada> bolsas, LocalDate hoje) {
        exigirStatus(StatusRequisicao.ACEITA, "Requisição não está aceita");

        PedidoDeHemocomponente pedido = pedido();
        double volumeSelecionado = 0;

        for (BolsaReservada bolsa : bolsas) {
            if (!bolsa.hemocentroId().equals(hemocentroId)) {
                throw ConflitoException.bolsaNaoServe(
                    "Hemocomponente " + bolsa.bolsaId() + " não pertence ao hemocentro da requisição");
            }
            if (!bolsa.atende(pedido, hoje)) {
                throw ConflitoException.bolsaNaoServe(
                    "Hemocomponente " + bolsa.bolsaId() + " não está disponível ou não é compatível");
            }
            volumeSelecionado += bolsa.volume().mililitros();
        }

        if (volumeSelecionado < pedido.volume().mililitros()) {
            throw RegraVioladaException.volumeInsuficiente(volumeSelecionado, pedido.volume().mililitros());
        }

        this.status = StatusRequisicao.ALOCADA;
    }

    // I2: ALOCADA -> EM_TRANSITO (o hemocentro despacha o lote)
    public void despachar(Instant quando) {
        exigirStatus(StatusRequisicao.ALOCADA,
            "Requisição precisa estar ALOCADA (está " + status + ")");
        this.dataEnvio = Objects.requireNonNull(quando, "Data de envio é obrigatória");
        this.status = StatusRequisicao.EM_TRANSITO;
    }

    // I2: EM_TRANSITO -> ATENDIDA (o hospital confirma o recebimento)
    public void confirmarRecebimento(Instant quando) {
        exigirStatus(StatusRequisicao.EM_TRANSITO,
            "Requisição precisa estar EM_TRANSITO (está " + status + ")");
        this.dataEntrega = Objects.requireNonNull(quando, "Data de entrega é obrigatória");
        this.status = StatusRequisicao.ATENDIDA;
    }

    private void exigirStatus(StatusRequisicao esperado, String mensagem) {
        if (status != esperado) {
            throw ConflitoException.transicaoInvalida(mensagem);
        }
    }

    // Getters e Setters
    
    // id
    public Long getId(){
        return this.id;
    }
    public void setId(Long id){
        this.id = id;
    }

    // dataCriacao
    public Instant getDataCriacao(){
        return this.dataCriacao;
    }
    public void setDataCriacao(Instant dataCriacao){
        this.dataCriacao = dataCriacao;
    }

    // hospitalId
    public Long getHospitalId(){
        return this.hospitalId;
    }
    public void setHospitalId(Long hospitalId){
        this.hospitalId = hospitalId;
    }

    // tipo
    public TipoHemocomponente getTipo(){
        return this.tipo;
    }
    public void setTipo(TipoHemocomponente tipo){
        this.tipo = tipo;
    }

    // abo
    public TipoABO getAbo(){
        return this.abo;
    }
    public void setAbo(TipoABO abo){
        this.abo = abo;
    }

    // rh
    public FatorRh getRh(){
        return this.rh;
    }
    public void setRh(FatorRh rh){
        this.rh = rh;
    }

    // volumeMl
    public double getVolumeMl(){
        return this.volumeMl;
    }
    public void setvolumeMl(double volumeMl){
        this.volumeMl = volumeMl;
    }

    // prioridade
    public Prioridade getPrioridade(){
        return this.prioridade;
    }
    public void setPrioridade(Prioridade prioridade){
        this.prioridade = prioridade;
    }

    // status
    public StatusRequisicao getStatus(){
        return this.status;
    }
    public void setStatus(StatusRequisicao status){
        this.status = status;
    }

    // observacoes
    public String getObservacoes(){
        return this.observacoes;
    }
    public void setObservacoes(String observacoes){
        this.observacoes = observacoes;
    }

    // motivoRecusa
    public String getMotivoRecusa(){
        return this.motivoRecusa;
    }
    public void setMotivoRecusa(String motivoRecusa){
        this.motivoRecusa = motivoRecusa;
    }

    // hemocentroId
    public Long getHemocentroId(){
        return this.hemocentroId;
    }
    public void setHemocentroId(Long hemocentroId){
        this.hemocentroId = hemocentroId;
    }

    // dataEnvio
    public Instant getDataEnvio(){
        return this.dataEnvio;
    }
    public void setDataEnvio(Instant dataEnvio){
        this.dataEnvio = dataEnvio;
    }

    // dataEntrega
    public Instant getDataEntrega(){
        return this.dataEntrega;
    }
    public void setDataEntrega(Instant dataEntrega){
        this.dataEntrega = dataEntrega;
    }
}