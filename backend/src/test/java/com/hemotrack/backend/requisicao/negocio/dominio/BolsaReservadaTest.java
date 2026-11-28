package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.Validade;

// Objeto de valor BolsaReservada: a bolsa como a Requisicao a ve no momento da alocacao.
// Teste de unidade puro. Os cenarios seguem os criterios da historia ancora (B.2).
class BolsaReservadaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final Long HEMOCENTRO = 7L;
    private static final TipoSanguineo O_NEGATIVO = new TipoSanguineo(TipoABO.O, FatorRh.NEGATIVO);
    private static final TipoSanguineo A_POSITIVO = new TipoSanguineo(TipoABO.A, FatorRh.POSITIVO);

    // pedido da historia ancora: 300 ml de hemacias O negativo
    private static final PedidoDeHemocomponente PEDIDO =
        new PedidoDeHemocomponente(TipoHemocomponente.HEMACIAS, O_NEGATIVO, new Volume(300));

    private BolsaReservada bolsa(TipoHemocomponente tipo, TipoSanguineo tipoSanguineo, LocalDate validade) {
        return new BolsaReservada(1L, HEMOCENTRO, tipo, tipoSanguineo, new Volume(300), new Validade(validade));
    }

    @Test
    void semIdDaBolsa_eRecusadaNoConstrutor() {
        assertThatThrownBy(() -> new BolsaReservada(null, HEMOCENTRO, TipoHemocomponente.HEMACIAS,
                O_NEGATIVO, new Volume(300), new Validade(HOJE)))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Id da bolsa é obrigatório");
    }

    @Test
    void semValidade_eRecusadaNoConstrutor() {
        assertThatThrownBy(() -> new BolsaReservada(1L, HEMOCENTRO, TipoHemocomponente.HEMACIAS,
                O_NEGATIVO, new Volume(300), null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Validade é obrigatória");
    }

    // CA1: mesmo tipo, compativel e com validade futura -> atende
    @Test
    void compativelEDentroDaValidade_atendeOPedido() {
        assertThat(bolsa(TipoHemocomponente.HEMACIAS, O_NEGATIVO, HOJE.plusDays(10)).atende(PEDIDO, HOJE)).isTrue();
    }

    // CA2: bolsa que vence hoje -> nao atende
    @Test
    void bolsaQueVenceHoje_naoAtende() {
        assertThat(bolsa(TipoHemocomponente.HEMACIAS, O_NEGATIVO, HOJE).atende(PEDIDO, HOJE)).isFalse();
    }

    // CA3: bolsa A positivo para pedido O negativo -> nao atende
    @Test
    void incompativelEmAboRh_naoAtende() {
        assertThat(bolsa(TipoHemocomponente.HEMACIAS, A_POSITIVO, HOJE.plusDays(10)).atende(PEDIDO, HOJE)).isFalse();
    }

    // I6: outro hemocomponente nao atende, mesmo compativel e valido
    @Test
    void outroHemocomponente_naoAtende() {
        assertThat(bolsa(TipoHemocomponente.PLASMA, O_NEGATIVO, HOJE.plusDays(10)).atende(PEDIDO, HOJE)).isFalse();
    }
}