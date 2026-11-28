package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;

// Objeto de valor TipoSanguineo (ABO + Rh): teste de unidade puro.
// A matriz de compatibilidade e a da Compatibilidade (AED); aqui so confirmamos que o VO a usa
// na direcao certa: receptor (o pedido) recebendo do doador (a bolsa).
class TipoSanguineoTest {

    private static final TipoSanguineo O_NEGATIVO = new TipoSanguineo(TipoABO.O, FatorRh.NEGATIVO);
    private static final TipoSanguineo A_POSITIVO = new TipoSanguineo(TipoABO.A, FatorRh.POSITIVO);
    private static final TipoSanguineo AB_POSITIVO = new TipoSanguineo(TipoABO.AB, FatorRh.POSITIVO);
    private static final TipoSanguineo AB_NEGATIVO = new TipoSanguineo(TipoABO.AB, FatorRh.NEGATIVO);
    private static final TipoSanguineo O_POSITIVO = new TipoSanguineo(TipoABO.O, FatorRh.POSITIVO);

    // validacao no construtor: ABO e Rh sao obrigatorios
    @Test
    void semAbo_eRecusadoNoConstrutor() {
        assertThatThrownBy(() -> new TipoSanguineo(null, FatorRh.NEGATIVO))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("ABO é obrigatório");
    }

    @Test
    void semRh_eRecusadoNoConstrutor() {
        assertThatThrownBy(() -> new TipoSanguineo(TipoABO.O, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Fator Rh é obrigatório");
    }

    @Test
    void mesmoAboEMesmoRh_saoOMesmoValor() {
        assertThat(new TipoSanguineo(TipoABO.O, FatorRh.NEGATIVO)).isEqualTo(O_NEGATIVO);
    }

    // hemacias: O negativo doa para todos
    @Test
    void hemacias_aPositivoRecebeDeONegativo() {
        assertThat(A_POSITIVO.podeReceberDe(O_NEGATIVO, TipoHemocomponente.HEMACIAS)).isTrue();
    }

    // CA3 da HU06: bolsa A positivo para pedido O negativo e incompativel
    @Test
    void hemacias_oNegativoNaoRecebeDeAPositivo() {
        assertThat(O_NEGATIVO.podeReceberDe(A_POSITIVO, TipoHemocomponente.HEMACIAS)).isFalse();
    }

    // CA1 da HU06: mesmo tipo sanguineo e compativel
    @Test
    void hemacias_oNegativoRecebeDeONegativo() {
        assertThat(O_NEGATIVO.podeReceberDe(O_NEGATIVO, TipoHemocomponente.HEMACIAS)).isTrue();
    }

    // o tipo de hemocomponente muda a regra: no plasma, AB doa para todos (o inverso das hemacias)
    @Test
    void plasma_oPositivoRecebeDeABNegativo() {
        assertThat(O_POSITIVO.podeReceberDe(AB_NEGATIVO, TipoHemocomponente.PLASMA)).isTrue();
    }

    @Test
    void plasma_abPositivoNaoRecebeDeOPositivo() {
        assertThat(AB_POSITIVO.podeReceberDe(O_POSITIVO, TipoHemocomponente.PLASMA)).isFalse();
    }

    // forma curta usada nas mensagens e na tela: "O-", "AB+"
    @Test
    void toString_usaANotacaoCurta() {
        assertThat(O_NEGATIVO).hasToString("O-");
        assertThat(AB_POSITIVO).hasToString("AB+");
    }
}