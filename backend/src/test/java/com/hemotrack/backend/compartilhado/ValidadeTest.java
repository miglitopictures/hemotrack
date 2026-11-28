package com.hemotrack.backend.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

// Objeto de valor Validade: teste de unidade puro.
class ValidadeTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

    @Test
    void semData_eRecusadaNoConstrutor() {
        assertThatThrownBy(() -> new Validade(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("Data de validade é obrigatória");
    }

    @Test
    void mesmaData_eOMesmoValor() {
        assertThat(new Validade(HOJE)).isEqualTo(new Validade(LocalDate.of(2026, 12, 1)));
    }

    // regra do glossario: a bolsa vence NO dia da validade (CA2 da HU06 e cenario Gherkin da B.3)
    @Test
    void venceNoProprioDiaDaValidade() {
        assertThat(new Validade(HOJE).venceuEm(HOJE)).isTrue();
    }

    @Test
    void depoisDaValidade_estaVencida() {
        assertThat(new Validade(HOJE.minusDays(1)).venceuEm(HOJE)).isTrue();
    }

    @Test
    void antesDaValidade_naoEstaVencida() {
        assertThat(new Validade(HOJE.plusDays(1)).venceuEm(HOJE)).isFalse();
    }

    // FEFO (First Expired, First Out): ordenar validades poe a mais proxima primeiro
    @Test
    void ordenarValidades_poeAMaisProximaPrimeiro() {
        Validade daquiA10Dias = new Validade(HOJE.plusDays(10));
        Validade amanha = new Validade(HOJE.plusDays(1));
        Validade daquiA5Dias = new Validade(HOJE.plusDays(5));

        List<Validade> validades = new ArrayList<>(List.of(daquiA10Dias, amanha, daquiA5Dias));
        Collections.sort(validades);

        assertThat(validades).containsExactly(amanha, daquiA5Dias, daquiA10Dias);
    }
}