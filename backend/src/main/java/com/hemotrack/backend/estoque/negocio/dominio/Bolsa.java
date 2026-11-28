package com.hemotrack.backend.estoque.negocio.dominio;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.Validade;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/**
 * Agregado Bolsa (Estoque): a unidade fisica de sangue com codigo, validade e localizacao.
 * Hemocomponente e so o TIPO da bolsa (TipoHemocomponente), como no glossario.
 *
 * A tabela continua "hemocomponentes" (o banco de producao nao muda). Reservar, despachar e entregar
 * passam pelos metodos do agregado; os setters ficam para o cadastro, seeds e testes.
 */
@Entity
@Table(name = "hemocomponentes")
public class Bolsa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // codigo impresso na bolsa; unico no sistema (409 no cadastro se repetir).
    @NotBlank
    @Column(name = "codigo_bolsa", nullable = false, unique = true)
    private String codigoBolsa;

    // bolsa de origem (fracionamento); opcional, ainda nao usada no fluxo.
    private Long bolsaOrigemId;

    @NotNull
    private Long instituicaoAtualId;

    private Long requisicaoAlocadaId; // preenchida apenas quando RESERVADO

    @NotNull
    @Enumerated(EnumType.STRING)
    private TipoHemocomponente tipo;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TipoABO abo;

    @NotNull
    @Enumerated(EnumType.STRING)
    private FatorRh rh;

    @Column(name = "volume_ml", nullable = false)
    private double volumeMl;

    @NotNull
    @Column(name = "data_coleta", nullable = false)
    private LocalDate dataColeta;

    @NotNull
    @Column(name = "data_validade", nullable = false)
    private LocalDate dataValidade;

    @CreationTimestamp
    @Column(name = "data_processamento", nullable = false, updatable = false)
    private Instant dataProcessamento;

    @NotNull
    @Enumerated(EnumType.STRING)
    private StatusHemocomponente status = StatusHemocomponente.DISPONIVEL;

    private boolean emTransito = false;

    // ---------- regras ----------

    // vencida a partir do dia da validade (HU02, cenario 3); mesma regra da Validade usada pela Requisicao.
    public boolean estaVencida(LocalDate hoje) {
        return new Validade(dataValidade).venceuEm(hoje);
    }

    // pode ser oferecida para uma requisicao (HU06).
    public boolean estaDisponivel(LocalDate hoje) {
        return status == StatusHemocomponente.DISPONIVEL && !estaVencida(hoje);
    }

    // HU06: so bolsa livre (DISPONIVEL) e reservada, e para uma requisicao so.
    public void reservarPara(Long requisicaoId) {
        if (status != StatusHemocomponente.DISPONIVEL) {
            throw ConflitoException.bolsaNaoServe("Hemocomponente " + id + " não está disponível ou não é compatível");
        }
        status = StatusHemocomponente.RESERVADO;
        requisicaoAlocadaId = requisicaoId;
    }

    // HU08: so bolsa reservada viaja no lote.
    public void despachar() {
        exigirReservada();
        emTransito = true;
    }

    // HU08: chegou ao hospital; continua RESERVADA para o paciente ate a transfusao.
    public void entregarEm(Long instituicaoId) {
        exigirReservada();
        emTransito = false;
        instituicaoAtualId = instituicaoId;
    }

    private void exigirReservada() {
        if (status != StatusHemocomponente.RESERVADO) {
            throw ConflitoException.transicaoInvalida("Bolsa " + id + " não está reservada (está " + status + ")");
        }
    }

    // ---------- getters e setters ----------

    public Long getId() { return id; }

    public String getCodigoBolsa() { return codigoBolsa; }
    public void setCodigoBolsa(String codigoBolsa) { this.codigoBolsa = codigoBolsa; }

    public Long getBolsaOrigemId() { return bolsaOrigemId; }
    public void setBolsaOrigemId(Long bolsaOrigemId) { this.bolsaOrigemId = bolsaOrigemId; }

    public Long getInstituicaoAtualId() { return instituicaoAtualId; }
    public void setInstituicaoAtualId(Long instituicaoAtualId) { this.instituicaoAtualId = instituicaoAtualId; }

    public Long getRequisicaoAlocadaId() { return requisicaoAlocadaId; }

    public TipoHemocomponente getTipo() { return tipo; }
    public void setTipo(TipoHemocomponente tipo) { this.tipo = tipo; }

    public TipoABO getAbo() { return abo; }
    public void setAbo(TipoABO abo) { this.abo = abo; }

    public FatorRh getRh() { return rh; }
    public void setRh(FatorRh rh) { this.rh = rh; }

    public double getVolumeMl() { return volumeMl; }
    public void setVolumeMl(double volumeMl) { this.volumeMl = volumeMl; }

    public LocalDate getDataColeta() { return dataColeta; }
    public void setDataColeta(LocalDate dataColeta) { this.dataColeta = dataColeta; }

    public LocalDate getDataValidade() { return dataValidade; }
    public void setDataValidade(LocalDate dataValidade) { this.dataValidade = dataValidade; }

    public Instant getDataProcessamento() { return dataProcessamento; }

    public StatusHemocomponente getStatus() { return status; }
    public void setStatus(StatusHemocomponente status) { this.status = status; }

    public boolean isEmTransito() { return emTransito; }
}