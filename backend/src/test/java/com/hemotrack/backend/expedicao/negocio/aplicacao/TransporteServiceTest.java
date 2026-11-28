package com.hemotrack.backend.expedicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;

import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.estoque.dados.HemocomponenteRepository;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsasDoEstoque;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

/**
 * HU08: o hemocentro despacha o lote (EM_TRANSITO) e o hospital confirma a entrega (ATENDIDA).
 */
@ExtendWith(MockitoExtension.class)
class TransporteServiceTest {

    private static final Long REQUISICAO = 1L;
    private static final Long HEMOCENTRO = 7L;
    private static final Long HOSPITAL = 3L;
    private static final Instant AGORA = Instant.parse("2026-11-09T12:00:00Z");

    @Mock
    private RequisicaoRepository requisicaoRepository;

    @Mock
    private HemocomponenteRepository hemocomponenteRepository;

    private TransporteService service;

    // relogio fixo: o teste sabe exatamente qual horario o service vai gravar.
    @BeforeEach
    void montarService() {
        Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
        // Requisicao e Estoque de verdade sobre os repositorios falsos: a Expedicao so fala com eles
        RequisicaoService requisicoes = new RequisicaoService(requisicaoRepository,
            new TelemetriaService(new SimpleMeterRegistry(), ObservationRegistry.create()));
        service = new TransporteService(requisicoes, new BolsasDoEstoque(hemocomponenteRepository), relogio);
    }

    // ---------- montagem dos dados ----------

    private Requisicao existeRequisicao(StatusRequisicao status) {
        Requisicao r = RequisicaoDeTeste.aberta(REQUISICAO, HOSPITAL, TipoHemocomponente.HEMACIAS);
        RequisicaoDeTeste.levarPara(r, status, HEMOCENTRO);
        when(requisicaoRepository.findById(REQUISICAO)).thenReturn(Optional.of(r));
        return r;
    }

    private Hemocomponente bolsaReservada(boolean emTransito) {
        Hemocomponente h = new Hemocomponente();
        h.setInstituicaoAtualId(HEMOCENTRO);
        h.setStatus(StatusHemocomponente.RESERVADO);
        h.setRequisicaoAlocadaId(REQUISICAO);
        h.setEmTransito(emTransito);
        return h;
    }

    private List<Hemocomponente> bolsasDaRequisicao(boolean emTransito) {
        List<Hemocomponente> bolsas = List.of(bolsaReservada(emTransito), bolsaReservada(emTransito));
        when(hemocomponenteRepository.findByRequisicaoAlocadaId(REQUISICAO)).thenReturn(bolsas);
        return bolsas;
    }

    private void saveDevolveOQueRecebeu() {
        when(requisicaoRepository.save(any(Requisicao.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    // ---------- enviar ----------

    @Test
    void enviarRequisicaoAlocada_ficaEmTransitoComHorarioDeEnvio() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        bolsasDaRequisicao(false);
        saveDevolveOQueRecebeu();

        Requisicao enviada = service.enviar(REQUISICAO);

        assertEquals(StatusRequisicao.EM_TRANSITO, enviada.getStatus());
        assertEquals(AGORA, enviada.getDataEnvio());
    }

    @Test
    void enviar_marcaAsBolsasDaRequisicaoComoEmTransito() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        List<Hemocomponente> bolsas = bolsasDaRequisicao(false);
        saveDevolveOQueRecebeu();

        service.enviar(REQUISICAO);

        for (Hemocomponente bolsa : bolsas) {
            assertTrue(bolsa.isEmTransito());
        }
        verify(hemocomponenteRepository).saveAll(bolsas);
    }

    @ParameterizedTest
    @EnumSource(value = StatusRequisicao.class, names = "ALOCADA", mode = EnumSource.Mode.EXCLUDE)
    void soEnviaRequisicaoAlocada(StatusRequisicao status) {
        existeRequisicao(status);

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.enviar(REQUISICAO));
        assertEquals("transicao-invalida", erro.getCodigo());
    }

    @Test
    void enviarRequisicaoInexistente_retorna404() {
        when(requisicaoRepository.findById(REQUISICAO)).thenReturn(Optional.empty());

        NaoEncontradoException erro = assertThrows(NaoEncontradoException.class,
            () -> service.enviar(REQUISICAO));
        assertEquals("Requisição não encontrada", erro.getMessage());
    }

    // ---------- receber (cenario 3: entrega concluida) ----------

    @Test
    void receberRequisicaoEmTransito_ficaAtendidaComHorarioDeEntrega() {
        existeRequisicao(StatusRequisicao.EM_TRANSITO);
        bolsasDaRequisicao(true);
        saveDevolveOQueRecebeu();

        Requisicao recebida = service.receber(REQUISICAO);

        assertEquals(StatusRequisicao.ATENDIDA, recebida.getStatus());
        assertEquals(AGORA, recebida.getDataEntrega());
    }

    @Test
    void receber_bolsasChegamAoEstoqueDoHospital() {
        existeRequisicao(StatusRequisicao.EM_TRANSITO);
        List<Hemocomponente> bolsas = bolsasDaRequisicao(true);
        saveDevolveOQueRecebeu();

        service.receber(REQUISICAO);

        for (Hemocomponente bolsa : bolsas) {
            assertFalse(bolsa.isEmTransito());
            assertEquals(HOSPITAL, bolsa.getInstituicaoAtualId());
            // continua reservada para o paciente da requisicao ate ser transfundida
            assertEquals(StatusHemocomponente.RESERVADO, bolsa.getStatus());
        }
        verify(hemocomponenteRepository).saveAll(bolsas);
    }

    @ParameterizedTest
    @EnumSource(value = StatusRequisicao.class, names = "EM_TRANSITO", mode = EnumSource.Mode.EXCLUDE)
    void soRecebeRequisicaoEmTransito(StatusRequisicao status) {
        existeRequisicao(status);

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.receber(REQUISICAO));
        assertEquals("transicao-invalida", erro.getCodigo());
    }

    // ---------- bolsas do lote (para a tela de planejamento e de monitoramento) ----------

    @Test
    void listaAsBolsasReservadasParaARequisicao() {
        existeRequisicao(StatusRequisicao.EM_TRANSITO);
        List<Hemocomponente> bolsas = bolsasDaRequisicao(true);

        assertEquals(BolsaDoEstoque.de(bolsas), service.listarBolsas(REQUISICAO));
    }

    @Test
    void listarBolsasDeRequisicaoInexistente_retorna404() {
        when(requisicaoRepository.findById(REQUISICAO)).thenReturn(Optional.empty());

        NaoEncontradoException erro = assertThrows(NaoEncontradoException.class,
            () -> service.listarBolsas(REQUISICAO));
        assertEquals("Requisição não encontrada", erro.getMessage());
    }
}
