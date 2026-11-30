package com.hemotrack.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoResumo;
import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.acesso.negocio.dominio.Papel;
import com.hemotrack.backend.acesso.negocio.dominio.StatusInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;

class TelemetriaServiceTest {
    @Test
    // so conta o que foi gravado: a 2a tentativa falha no banco e nao entra no contador.
    // (volume invalido nem chega aqui: a requisicao nao pode ser criada com volume zero, ver VolumeTest)
    void contadorIncluiSomenteCriacoesPersistidas() {
        var metricas = new SimpleMeterRegistry();
        var telemetria = new TelemetriaService(metricas, ObservationRegistry.create());
        var repository = mock(RequisicaoRepository.class);
        var instituicoes = mock(InstituicaoService.class);
        when(instituicoes.resumo(10L)).thenReturn(new InstituicaoResumo(
            10L, "Hospital", "Recife", TipoInstituicao.HOSPITAL, StatusInstituicao.APROVADA));
        var service = new RequisicaoService(repository, telemetria, instituicoes);
        var hospital = new UsuarioAutenticado(1L, 10L, Papel.OPERADOR);
        Requisicao requisicao = RequisicaoDeTeste.aberta(null, 10L, TipoHemocomponente.HEMACIAS);
        when(repository.save(any())).thenReturn(requisicao)
            .thenThrow(new IllegalStateException("banco indisponivel"));

        service.salvar(requisicao, hospital);
        assertThatThrownBy(() -> service.salvar(requisicao, hospital)).isInstanceOf(IllegalStateException.class);
        assertThat(metricas.get("hemotrack.requisicoes.criadas").counter().count()).isEqualTo(1);
    }

    @Test
    void timerContaConsultasComSucessoEComErroESempreFechaObservacao() {
        var metricas = new SimpleMeterRegistry();
        var observacoes = ObservationRegistry.create();
        var telemetria = new TelemetriaService(metricas, observacoes);
        assertThat(telemetria.consultar(() -> "resultado")).isEqualTo("resultado");
        assertThatThrownBy(() -> telemetria.consultar(() -> {
            throw new IllegalArgumentException("consulta rejeitada");
        })).isInstanceOf(IllegalArgumentException.class);
        assertThat(metricas.get("hemotrack.requisicoes.consulta").timer().count()).isEqualTo(2);
        assertThat(observacoes.getCurrentObservation()).isNull();
    }
}
