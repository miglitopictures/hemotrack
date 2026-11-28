package com.hemotrack.backend.requisicao.negocio.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

// Objeto de valor Volume: teste de unidade puro (sem Spring, sem banco, sem mock).
class VolumeTest {

    // I1: o volume pedido e maior que zero
    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0, -450.0, Double.NaN})
    void volumeZeroNegativoOuInvalido_eRecusadoNoConstrutor(double mililitros) {
        assertThatThrownBy(() -> new Volume(mililitros))
            .isInstanceOf(RegraVioladaException.class)
            .hasMessage("Volume da requisição deve ser maior que zero");
    }

    @Test
    void volumePositivo_guardaOsMililitros() {
        assertThat(new Volume(300).mililitros()).isEqualTo(300.0);
    }

    // objeto de valor: dois volumes com os mesmos mililitros sao o mesmo valor
    @Test
    void volumesComOsMesmosMililitros_saoIguais() {
        assertThat(new Volume(300)).isEqualTo(new Volume(300));
    }

    // imutavel: somar devolve um volume novo e nao altera os originais
    @Test
    void somar_devolveUmVolumeNovoSemAlterarOsOriginais() {
        Volume bolsa1 = new Volume(300);
        Volume bolsa2 = new Volume(150);

        Volume total = bolsa1.somar(bolsa2);

        assertThat(total).isEqualTo(new Volume(450));
        assertThat(bolsa1).isEqualTo(new Volume(300));
        assertThat(bolsa2).isEqualTo(new Volume(150));
    }

    // base da I7: a soma dos volumes alocados cobre o volume pedido
    @Test
    void cobre_quandoIgualOuMaiorQueOPedido() {
        Volume pedido = new Volume(450);

        assertThat(new Volume(450).cobre(pedido)).isTrue();
        assertThat(new Volume(500).cobre(pedido)).isTrue();
        assertThat(new Volume(300).cobre(pedido)).isFalse();
    }
}