package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

// Objeto de valor MotivoRecusa: teste de unidade puro.
class MotivoRecusaTest {

    // I3: recusa sempre tem motivo (null, "", "   " e quebras de linha sao recusados)
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", "\n"})
    void motivoVazio_eRecusadoNoConstrutor(String texto) {
        assertThatThrownBy(() -> new MotivoRecusa(texto))
            .isInstanceOf(RegraVioladaException.class)
            .hasMessage("Motivo da recusa é obrigatório");
    }

    @Test
    void motivoComTexto_guardaOTexto() {
        assertThat(new MotivoRecusa("Estoque insuficiente").texto()).isEqualTo("Estoque insuficiente");
    }

    // espacos nas pontas nao fazem parte do motivo
    @Test
    void espacosNasPontas_saoRemovidos() {
        assertThat(new MotivoRecusa("  Estoque insuficiente  ").texto()).isEqualTo("Estoque insuficiente");
    }

    @Test
    void mesmoTexto_eOMesmoValor() {
        assertThat(new MotivoRecusa("Estoque insuficiente"))
            .isEqualTo(new MotivoRecusa(" Estoque insuficiente "));
    }
}