package com.hemotrack.backend.indicadores.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;

import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.estoque.dados.BolsaRepository;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsasDoEstoque;
import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;
import com.hemotrack.backend.indicadores.apresentacao.IndicadoresResponse;
import com.hemotrack.backend.indicadores.apresentacao.IndicadoresResponse.DemandaComponente;
import com.hemotrack.backend.indicadores.apresentacao.IndicadoresResponse.EstoqueTipoSanguineo;
import com.hemotrack.backend.indicadores.negocio.aplicacao.IndicadoresService;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

/**
 * HU09: painel de indicadores da operacao (estoque, requisicoes e distribuicao).
 * Tudo e calculado na hora a partir do banco, entao o painel sempre reflete o estado atual.
 */
@ExtendWith(MockitoExtension.class)
class IndicadoresServiceTest {

    private static final Instant AGORA = Instant.parse("2026-11-09T12:00:00Z");
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 9);

    @Mock
    private RequisicaoRepository requisicaoRepository;

    @Mock
    private BolsaRepository bolsaRepository;

    private IndicadoresService service;

    @BeforeEach
    void montarService() {
        // Requisicao e Estoque de verdade sobre os repositorios falsos
        // os Indicadores so usam a interface publica da Requisicao (todas), que nao consulta o Acesso
        RequisicaoService requisicoes = new RequisicaoService(requisicaoRepository,
            new TelemetriaService(new SimpleMeterRegistry(), ObservationRegistry.create()),
            mock(InstituicaoService.class));
        service = new IndicadoresService(requisicoes, new BolsasDoEstoque(bolsaRepository),
            Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    // ---------- montagem dos dados ----------

    private Bolsa bolsa(TipoABO abo, FatorRh rh, int diasParaVencer) {
        Bolsa h = new Bolsa();
        h.setTipo(TipoHemocomponente.HEMACIAS);
        h.setAbo(abo);
        h.setRh(rh);
        h.setStatus(StatusHemocomponente.DISPONIVEL);
        h.setDataValidade(HOJE.plusDays(diasParaVencer));
        return h;
    }

    private void estoque(Bolsa... bolsas) {
        when(bolsaRepository.findByStatus(StatusHemocomponente.DISPONIVEL)).thenReturn(List.of(bolsas));
    }

    private Requisicao requisicao(TipoHemocomponente tipo, StatusRequisicao status) {
        Requisicao r = RequisicaoDeTeste.aberta(null, 10L, tipo);
        return RequisicaoDeTeste.levarPara(r, status, RequisicaoDeTeste.HEMOCENTRO_PADRAO);
    }

    private void requisicoes(Requisicao... lista) {
        when(requisicaoRepository.findAll()).thenReturn(new ArrayList<>(List.of(lista)));
    }

    // ---------- estoque ----------

    @Test
    void bolsasDisponiveis_naoContaAsVencidas() {
        estoque(
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 30),
            bolsa(TipoABO.A, FatorRh.POSITIVO, 10),
            bolsa(TipoABO.B, FatorRh.POSITIVO, 0) // vence hoje: ja nao serve
        );

        IndicadoresResponse indicadores = service.calcular();

        assertEquals(2, indicadores.bolsasDisponiveis());
    }

    @Test
    void bolsasProximasDoVencimento_saoAsQueVencemEmAte7Dias() {
        estoque(
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 3),
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 7),
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 8),
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 30)
        );

        IndicadoresResponse indicadores = service.calcular();

        assertEquals(2, indicadores.bolsasVencendo());
        assertEquals(7, indicadores.diasParaVencimento());
    }

    @Test
    void estoquePorTipoSanguineo_mostraOs8TiposMesmoSemBolsa() {
        estoque(
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 30),
            bolsa(TipoABO.O, FatorRh.NEGATIVO, 30),
            bolsa(TipoABO.A, FatorRh.POSITIVO, 30)
        );

        List<EstoqueTipoSanguineo> porTipo = service.calcular().estoquePorTipoSanguineo();

        assertEquals(8, porTipo.size());
        assertEquals(new EstoqueTipoSanguineo("A+", 1), porTipo.get(0));
        assertEquals(new EstoqueTipoSanguineo("B+", 0), porTipo.get(2));
        assertEquals(new EstoqueTipoSanguineo("O-", 2), porTipo.get(7));
    }

    // ---------- requisicoes e distribuicao ----------

    @Test
    void requisicoesPendentesEmTransporteEEntregues() {
        requisicoes(
            requisicao(TipoHemocomponente.HEMACIAS, StatusRequisicao.ABERTA),
            requisicao(TipoHemocomponente.HEMACIAS, StatusRequisicao.ABERTA),
            requisicao(TipoHemocomponente.PLASMA, StatusRequisicao.EM_TRANSITO),
            requisicao(TipoHemocomponente.PLAQUETAS, StatusRequisicao.ATENDIDA),
            requisicao(TipoHemocomponente.PLAQUETAS, StatusRequisicao.ACEITA)
        );

        IndicadoresResponse indicadores = service.calcular();

        assertEquals(2, indicadores.requisicoesPendentes());
        assertEquals(1, indicadores.requisicoesEmTransporte());
        assertEquals(1, indicadores.requisicoesEntregues());
    }

    @Test
    void componentesMaisSolicitados_doMaisPedidoParaOMenos() {
        requisicoes(
            requisicao(TipoHemocomponente.PLASMA, StatusRequisicao.ABERTA),
            requisicao(TipoHemocomponente.HEMACIAS, StatusRequisicao.ATENDIDA),
            requisicao(TipoHemocomponente.HEMACIAS, StatusRequisicao.ABERTA),
            requisicao(TipoHemocomponente.HEMACIAS, StatusRequisicao.RECUSADA)
        );

        List<DemandaComponente> demanda = service.calcular().demandaPorComponente();

        assertEquals(4, demanda.size()); // todos os componentes aparecem, mesmo sem pedido
        assertEquals(new DemandaComponente(TipoHemocomponente.HEMACIAS, 3, 1), demanda.get(0));
        assertEquals(new DemandaComponente(TipoHemocomponente.PLASMA, 1, 0), demanda.get(1));
        assertEquals(0, demanda.get(3).pedidos());
    }

    @Test
    void semDadosNenhum_tudoZeradoSemErro() {
        IndicadoresResponse indicadores = service.calcular();

        assertEquals(0, indicadores.bolsasDisponiveis());
        assertEquals(0, indicadores.requisicoesPendentes());
        assertEquals(8, indicadores.estoquePorTipoSanguineo().size());
        assertEquals(AGORA, indicadores.geradoEm());
    }
}
