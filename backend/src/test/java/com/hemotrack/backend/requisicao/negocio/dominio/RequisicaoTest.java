package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.Validade;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoProcessavelException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;
// Agregado Requisicao: teste de unidade puro (sem Spring, sem banco, sem mock).
// A raiz e o unico ponto de alteracao: cada metodo confere as invariantes antes de mudar o estado.
class RequisicaoTest {

    private static final Long HOSPITAL = 10L;
    private static final Long HEMOCENTRO = 7L;

    // pedido da historia ancora (B.2): 300 ml de hemacias O negativo
    private static final PedidoDeHemocomponente PEDIDO = new PedidoDeHemocomponente(
        TipoHemocomponente.HEMACIAS, new TipoSanguineo(TipoABO.O, FatorRh.NEGATIVO), new Volume(300));

    private Requisicao novaRequisicao() {
        return new Requisicao(HOSPITAL, PEDIDO, Prioridade.URGENCIA, "Paciente em cirurgia");
    }

    private Requisicao requisicaoAceita() {
        Requisicao requisicao = novaRequisicao();
        requisicao.aceitar(HEMOCENTRO, new Volume(300));
        return requisicao;
    }

    // "hoje" do cenario Gherkin da B.3
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final TipoSanguineo O_NEGATIVO = new TipoSanguineo(TipoABO.O, FatorRh.NEGATIVO);
    private static final TipoSanguineo A_POSITIVO = new TipoSanguineo(TipoABO.A, FatorRh.POSITIVO);

    // bolsa de hemacias no hemocentro que aceitou, com validade relativa a HOJE
    private BolsaReservada bolsa(Long id, TipoSanguineo tipoSanguineo, double ml, int diasParaVencer) {
        return new BolsaReservada(id, HEMOCENTRO, TipoHemocomponente.HEMACIAS, tipoSanguineo,
                                  new Volume(ml), new Validade(HOJE.plusDays(diasParaVencer)));
    }

    private static final Instant AGORA = Instant.parse("2026-12-01T10:00:00Z");

    private Requisicao requisicaoAlocada() {
        Requisicao requisicao = requisicaoAceita();
        requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 300, 10)), HOJE);
        return requisicao;
    }

    // ---------- criar ----------

    @Test
    void novaRequisicao_nasceAbertaComOPedido() {
        Requisicao requisicao = novaRequisicao();

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ABERTA);
        assertThat(requisicao.pedido()).isEqualTo(PEDIDO);
        assertThat(requisicao.getHospitalId()).isEqualTo(HOSPITAL);
        assertThat(requisicao.getPrioridade()).isEqualTo(Prioridade.URGENCIA);
        assertThat(requisicao.getHemocentroId()).isNull();
    }

    @Test
    void semHospital_eRecusadaNoConstrutor() {
        assertThatThrownBy(() -> new Requisicao(null, PEDIDO, Prioridade.NORMAL, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Hospital é obrigatório");
    }

    // ---------- aceitar (I2, I8) ----------
    // I8: so aceita se o volume das bolsas compativeis disponiveis no hemocentro cobre o pedido (#65)

    @Test
    void aceitar_estoqueCobrePedido_ficaAceitaPeloHemocentro() {
        Requisicao requisicao = novaRequisicao();

        requisicao.aceitar(HEMOCENTRO, new Volume(450));

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
        assertThat(requisicao.getHemocentroId()).isEqualTo(HEMOCENTRO);
    }

    @Test
    void aceitar_estoqueIgualAoPedido_aceita() {
        Requisicao requisicao = novaRequisicao();

        requisicao.aceitar(HEMOCENTRO, new Volume(300));

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    @Test
    void aceitar_estoqueMenorQuePedido_bloqueiaEContinuaAbertaSemHemocentro() {
        Requisicao requisicao = novaRequisicao();

        assertThatThrownBy(() -> requisicao.aceitar(HEMOCENTRO, new Volume(299)))
            .isInstanceOf(NaoProcessavelException.class)
            .hasMessageContaining("Estoque compatível insuficiente");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ABERTA);
        assertThat(requisicao.getHemocentroId()).isNull();
    }

    @Test
    void aceitar_semNenhumEstoque_bloqueia() {
        Requisicao requisicao = novaRequisicao();

        // Volume nao aceita zero (I1): "sem estoque" chega como null
        assertThatThrownBy(() -> requisicao.aceitar(HEMOCENTRO, null))
            .isInstanceOf(NaoProcessavelException.class);
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ABERTA);
    }

    @Test
    void aceitar_requisicaoJaAceita_conflitoMesmoComEstoqueENaoTrocaOHemocentro() {
        Requisicao requisicao = requisicaoAceita();

        // o status e conferido antes do estoque: continua 409, como antes do #65
        assertThatThrownBy(() -> requisicao.aceitar(99L, new Volume(1000)))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não está aberta");
        assertThat(requisicao.getHemocentroId()).isEqualTo(HEMOCENTRO);
    }

    // ---------- visibilidade (#17) ----------
    // o hospital ve as proprias; o hemocentro ve as abertas (para analisar) e as que aceitou ou recusou

    private static final Long OUTRO_HOSPITAL = 11L;
    private static final Long OUTRO_HEMOCENTRO = 8L;

    @Test
    void visivelPara_hospitalQueFezOPedido_ve() {
        assertThat(novaRequisicao().visivelPara(HOSPITAL, TipoInstituicao.HOSPITAL)).isTrue();
    }

    @Test
    void visivelPara_outroHospital_naoVe() {
        assertThat(novaRequisicao().visivelPara(OUTRO_HOSPITAL, TipoInstituicao.HOSPITAL)).isFalse();
    }

    @Test
    void visivelPara_qualquerHemocentro_veRequisicaoAberta() {
        assertThat(novaRequisicao().visivelPara(OUTRO_HEMOCENTRO, TipoInstituicao.HEMOCENTRO)).isTrue();
    }

    @Test
    void visivelPara_hemocentroQueAceitou_ve() {
        assertThat(requisicaoAceita().visivelPara(HEMOCENTRO, TipoInstituicao.HEMOCENTRO)).isTrue();
    }

    @Test
    void visivelPara_outroHemocentro_naoVeRequisicaoAceita() {
        assertThat(requisicaoAceita().visivelPara(OUTRO_HEMOCENTRO, TipoInstituicao.HEMOCENTRO)).isFalse();
    }

    @Test
    void visivelPara_soOHemocentroQueRecusouVeARecusa() {
        Requisicao requisicao = novaRequisicao();
        requisicao.recusar(HEMOCENTRO, "Estoque insuficiente");

        assertThat(requisicao.visivelPara(HEMOCENTRO, TipoInstituicao.HEMOCENTRO)).isTrue();
        assertThat(requisicao.visivelPara(OUTRO_HEMOCENTRO, TipoInstituicao.HEMOCENTRO)).isFalse();
    }

    // o hospital continua vendo a propria requisicao depois que o hemocentro decide (HU04)
    @Test
    void visivelPara_hospitalDono_veDepoisDoAceite() {
        assertThat(requisicaoAceita().visivelPara(HOSPITAL, TipoInstituicao.HOSPITAL)).isTrue();
    }

    // ---------- recusar (I2, I3) ----------

    @Test
    void recusar_comMotivo_ficaRecusadaEGuardaOMotivo() {
        Requisicao requisicao = novaRequisicao();

        requisicao.recusar(HEMOCENTRO,"  Estoque insuficiente ");

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.RECUSADA);
        assertThat(requisicao.getMotivoRecusa()).isEqualTo("Estoque insuficiente");
        assertThat(requisicao.getHemocentroId()).isEqualTo(HEMOCENTRO);
    }

    @Test
    void recusar_semMotivo_regraVioladaEContinuaAberta() {
        Requisicao requisicao = novaRequisicao();

        assertThatThrownBy(() -> requisicao.recusar(HEMOCENTRO,"   "))
            .isInstanceOf(RegraVioladaException.class)
            .hasMessage("Motivo da recusa é obrigatório");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ABERTA);
    }

    // o status e conferido antes do motivo: nao aberta + sem motivo = 409 (como hoje na API)
    @Test
    void recusar_requisicaoNaoAberta_conflitoMesmoSemMotivo() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.recusar(HEMOCENTRO,""))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não está aberta");
    }

    // ---------- alterarPrioridade (I4) ----------

    @Test
    void alterarPrioridade_requisicaoAberta_muda() {
        Requisicao requisicao = novaRequisicao();

        requisicao.alterarPrioridade(Prioridade.NORMAL);

        assertThat(requisicao.getPrioridade()).isEqualTo(Prioridade.NORMAL);
    }

    @Test
    void alterarPrioridade_requisicaoNaoAberta_conflitoENaoMuda() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.alterarPrioridade(Prioridade.NORMAL))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não está aberta");
        assertThat(requisicao.getPrioridade()).isEqualTo(Prioridade.URGENCIA);
    }

        // ---------- alocar (I5, I6, I7; tudo ou nada) ----------

    // CA1: bolsa O negativo de 300 ml com validade futura -> ALOCADA
    @Test
    void alocar_bolsaCompativelDentroDaValidade_ficaAlocada() {
        Requisicao requisicao = requisicaoAceita();

        requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 300, 10)), HOJE);

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ALOCADA);
    }

    // CA2 (cenario Gherkin da B.3): bolsa que vence hoje -> conflito e continua ACEITA
    @Test
    void alocar_bolsaQueVenceHoje_conflitoEContinuaAceita() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 300, 0)), HOJE))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Hemocomponente 1 não está disponível ou não é compatível");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    // CA3: bolsa A positivo para pedido O negativo -> conflito e nada muda
    @Test
    void alocar_bolsaIncompativel_conflitoEContinuaAceita() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.alocar(List.of(bolsa(1L, A_POSITIVO, 300, 10)), HOJE))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Hemocomponente 1 não está disponível ou não é compatível");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    // CA4 / I7: soma dos volumes menor que o pedido -> regra violada (400) e nada muda
    @Test
    void alocar_volumeInsuficiente_regraVioladaEContinuaAceita() {
        Requisicao requisicao = requisicaoAceita(); // pedido de 300 ml

        assertThatThrownBy(() -> requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 200, 10)), HOJE))
            .isInstanceOf(RegraVioladaException.class)
            .hasMessage("Volume selecionado (200.0 ml) não atende ao solicitado (300.0 ml)");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    // I7: duas bolsas que somadas cobrem o pedido
    @Test
    void alocar_duasBolsasQueSomadasCobremOPedido_ficaAlocada() {
        Requisicao requisicao = requisicaoAceita(); // 300 ml

        requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 150, 10), bolsa(2L, O_NEGATIVO, 150, 5)), HOJE);

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ALOCADA);
    }

    @Test
    void alocar_semBolsas_regraVioladaEContinuaAceita() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.alocar(List.of(), HOJE))
            .isInstanceOf(RegraVioladaException.class)
            .hasMessage("Volume selecionado (0.0 ml) não atende ao solicitado (300.0 ml)");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    // tudo ou nada: a segunda bolsa falha, entao nenhuma e alocada
    @Test
    void alocar_umaBolsaRuimNoMeio_nadaEAlocado() {
        Requisicao requisicao = requisicaoAceita();
        List<BolsaReservada> bolsas = List.of(bolsa(1L, O_NEGATIVO, 300, 10), bolsa(2L, O_NEGATIVO, 300, 0));

        assertThatThrownBy(() -> requisicao.alocar(bolsas, HOJE))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Hemocomponente 2 não está disponível ou não é compatível");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    // I5: so se aloca requisicao ACEITA
    @Test
    void alocar_requisicaoAindaAberta_conflito() {
        Requisicao requisicao = novaRequisicao();

        assertThatThrownBy(() -> requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 300, 10)), HOJE))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não está aceita");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ABERTA);
    }

    // I5: so bolsas do hemocentro que aceitou
    @Test
    void alocar_bolsaDeOutroHemocentro_conflito() {
        Requisicao requisicao = requisicaoAceita();
        BolsaReservada deOutroHemocentro = new BolsaReservada(1L, 99L, TipoHemocomponente.HEMACIAS,
            O_NEGATIVO, new Volume(300), new Validade(HOJE.plusDays(10)));

        assertThatThrownBy(() -> requisicao.alocar(List.of(deOutroHemocentro), HOJE))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Hemocomponente 1 não pertence ao hemocentro da requisição");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
    }

    // ---------- despachar e confirmarRecebimento (I2) ----------

    @Test
    void despachar_requisicaoAlocada_ficaEmTransitoComDataDeEnvio() {
        Requisicao requisicao = requisicaoAlocada();

        requisicao.despachar(AGORA);

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.EM_TRANSITO);
        assertThat(requisicao.getDataEnvio()).isEqualTo(AGORA);
    }

    @Test
    void despachar_requisicaoNaoAlocada_conflito() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.despachar(AGORA))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição precisa estar ALOCADA (está ACEITA)");
        assertThat(requisicao.getDataEnvio()).isNull();
    }

    @Test
    void confirmarRecebimento_requisicaoEmTransito_ficaAtendidaComDataDeEntrega() {
        Requisicao requisicao = requisicaoAlocada();
        requisicao.despachar(AGORA);
        Instant chegada = AGORA.plusSeconds(3600);

        requisicao.confirmarRecebimento(chegada);

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ATENDIDA);
        assertThat(requisicao.getDataEntrega()).isEqualTo(chegada);
    }

    @Test
    void confirmarRecebimento_requisicaoNaoEmTransito_conflito() {
        Requisicao requisicao = requisicaoAlocada();

        assertThatThrownBy(() -> requisicao.confirmarRecebimento(AGORA))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição precisa estar EM_TRANSITO (está ALOCADA)");
    }

    // I2: depois de despachado, o lote ja saiu; nao se cancela mais
    @Test
    void cancelar_requisicaoEmTransito_conflito() {
        Requisicao requisicao = requisicaoAlocada();
        requisicao.despachar(AGORA);

        assertThatThrownBy(requisicao::cancelar)
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não pode ser cancelada (está EM_TRANSITO)");
    }

    // ---------- cancelar (I2: de ABERTA, ACEITA ou ALOCADA) ----------

    @Test
    void cancelar_requisicaoAberta_ficaCancelada() {
        Requisicao requisicao = novaRequisicao();

        requisicao.cancelar();

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.CANCELADA);
    }

    @Test
    void cancelar_requisicaoAceita_ficaCancelada() {
        Requisicao requisicao = requisicaoAceita();

        requisicao.cancelar();

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.CANCELADA);
    }

    @Test
    void cancelar_requisicaoRecusada_conflito() {
        Requisicao requisicao = novaRequisicao();
        requisicao.recusar(HEMOCENTRO,"Estoque insuficiente");

        assertThatThrownBy(requisicao::cancelar)
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não pode ser cancelada (está RECUSADA)");
    }

    @Test
    void cancelar_requisicaoAlocada_ficaCancelada() {
        Requisicao requisicao = requisicaoAceita();
        requisicao.alocar(List.of(bolsa(1L, O_NEGATIVO, 300, 10)), HOJE);

        requisicao.cancelar();

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.CANCELADA);
    }
}