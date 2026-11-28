package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;

// Objeto de valor PedidoDeHemocomponente (tipo + tipo sanguineo + volume): teste de unidade puro.
class PedidoDeHemocomponenteTest {

    private static final TipoSanguineo O_NEGATIVO = new TipoSanguineo(TipoABO.O, FatorRh.NEGATIVO);
    private static final TipoSanguineo A_POSITIVO = new TipoSanguineo(TipoABO.A, FatorRh.POSITIVO);

    // pedido da historia ancora (B.2): 300 ml de hemacias O negativo
    private static final PedidoDeHemocomponente PEDIDO =
        new PedidoDeHemocomponente(TipoHemocomponente.HEMACIAS, O_NEGATIVO, new Volume(300));

    @Test
    void semTipo_eRecusadoNoConstrutor() {
        assertThatThrownBy(() -> new PedidoDeHemocomponente(null, O_NEGATIVO, new Volume(300)))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Tipo de hemocomponente é obrigatório");
    }

    @Test
    void semTipoSanguineo_eRecusadoNoConstrutor() {
        assertThatThrownBy(() -> new PedidoDeHemocomponente(TipoHemocomponente.HEMACIAS, null, new Volume(300)))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Tipo sanguíneo é obrigatório");
    }

    @Test
    void semVolume_eRecusadoNoConstrutor() {
        assertThatThrownBy(() -> new PedidoDeHemocomponente(TipoHemocomponente.HEMACIAS, O_NEGATIVO, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Volume é obrigatório");
    }

    @Test
    void mesmosDados_saoOMesmoValor() {
        assertThat(new PedidoDeHemocomponente(TipoHemocomponente.HEMACIAS, O_NEGATIVO, new Volume(300)))
            .isEqualTo(PEDIDO);
    }

    // CA1 da HU06: bolsa de hemacias O negativo atende o pedido de hemacias O negativo
    @Test
    void bolsaDoMesmoTipoECompativel_atendeOPedido() {
        assertThat(PEDIDO.atendidoPor(TipoHemocomponente.HEMACIAS, O_NEGATIVO)).isTrue();
    }

    // CA3 da HU06: bolsa A positivo nao atende pedido O negativo
    @Test
    void bolsaIncompativelEmAboRh_naoAtendeOPedido() {
        assertThat(PEDIDO.atendidoPor(TipoHemocomponente.HEMACIAS, A_POSITIVO)).isFalse();
    }

    // I6: o tipo de hemocomponente tem que ser o pedido, mesmo com ABO/Rh compativel
    @Test
    void bolsaDeOutroHemocomponente_naoAtendeOPedido() {
        assertThat(PEDIDO.atendidoPor(TipoHemocomponente.PLASMA, O_NEGATIVO)).isFalse();
    }
}