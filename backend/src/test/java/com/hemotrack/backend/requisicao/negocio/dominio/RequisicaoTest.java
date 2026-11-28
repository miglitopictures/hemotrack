package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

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
        requisicao.aceitar(HEMOCENTRO);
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

    // ---------- aceitar (I2) ----------

    @Test
    void aceitar_requisicaoAberta_ficaAceitaPeloHemocentro() {
        Requisicao requisicao = novaRequisicao();

        requisicao.aceitar(HEMOCENTRO);

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ACEITA);
        assertThat(requisicao.getHemocentroId()).isEqualTo(HEMOCENTRO);
    }

    @Test
    void aceitar_requisicaoJaAceita_conflitoENaoTrocaOHemocentro() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.aceitar(99L))
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não está aberta");
        assertThat(requisicao.getHemocentroId()).isEqualTo(HEMOCENTRO);
    }

    // ---------- recusar (I2, I3) ----------

    @Test
    void recusar_comMotivo_ficaRecusadaEGuardaOMotivo() {
        Requisicao requisicao = novaRequisicao();

        requisicao.recusar("  Estoque insuficiente ");

        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.RECUSADA);
        assertThat(requisicao.getMotivoRecusa()).isEqualTo("Estoque insuficiente");
    }

    @Test
    void recusar_semMotivo_regraVioladaEContinuaAberta() {
        Requisicao requisicao = novaRequisicao();

        assertThatThrownBy(() -> requisicao.recusar("   "))
            .isInstanceOf(RegraVioladaException.class)
            .hasMessage("Motivo da recusa é obrigatório");
        assertThat(requisicao.getStatus()).isEqualTo(StatusRequisicao.ABERTA);
    }

    // o status e conferido antes do motivo: nao aberta + sem motivo = 409 (como hoje na API)
    @Test
    void recusar_requisicaoNaoAberta_conflitoMesmoSemMotivo() {
        Requisicao requisicao = requisicaoAceita();

        assertThatThrownBy(() -> requisicao.recusar(""))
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
        requisicao.recusar("Estoque insuficiente");

        assertThatThrownBy(requisicao::cancelar)
            .isInstanceOf(ConflitoException.class)
            .hasMessage("Requisição não pode ser cancelada (está RECUSADA)");
    }
}