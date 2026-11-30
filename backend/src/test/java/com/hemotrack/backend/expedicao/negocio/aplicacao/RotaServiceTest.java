package com.hemotrack.backend.expedicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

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

import com.hemotrack.backend.acesso.dados.InstituicaoRepository;
import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.acesso.negocio.dominio.Instituicao;
import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoProcessavelException;
import com.hemotrack.backend.expedicao.apresentacao.RotaResponse;
import com.hemotrack.backend.expedicao.dados.MapaTransporte;
import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

/**
 * HU07: planejar a distribuicao do hemocentro ate o hospital da requisicao.
 */
@ExtendWith(MockitoExtension.class)
class RotaServiceTest {

    private static final Long REQUISICAO = 1L;
    private static final Long HEMOCENTRO = 7L;
    private static final Long HOSPITAL = 3L;

    @Mock
    private RequisicaoRepository requisicaoRepository;

    @Mock
    private InstituicaoRepository instituicaoRepository;

    private RotaService service;

    // o mapa e real (nao mock): ele e fixo e ja tem os proprios testes.
    @BeforeEach
    void montarService() {
        // Requisicao e Acesso de verdade sobre os repositorios falsos
        InstituicaoService instituicoes = new InstituicaoService(instituicaoRepository);
        RequisicaoService requisicoes = new RequisicaoService(requisicaoRepository,
            new TelemetriaService(new SimpleMeterRegistry(), ObservationRegistry.create()), instituicoes);
        service = new RotaService(requisicoes, instituicoes, new MapaTransporte());
    }

    // ---------- montagem dos dados ----------

    private void existeRequisicao(StatusRequisicao status) {
        Requisicao r = RequisicaoDeTeste.aberta(REQUISICAO, HOSPITAL, TipoHemocomponente.HEMACIAS);
        RequisicaoDeTeste.levarPara(r, status, HEMOCENTRO);
        when(requisicaoRepository.findById(REQUISICAO)).thenReturn(Optional.of(r));
    }

    private void existemInstituicoes(String municipioHemocentro, String municipioHospital) {
        Instituicao hemocentro = new Instituicao("HEMOPE", "11111111000111", TipoInstituicao.HEMOCENTRO,
            "Rua Joaquim Nabuco, 171", municipioHemocentro, null);
        Instituicao hospital = new Instituicao("Hospital Regional", "22222222000122", TipoInstituicao.HOSPITAL,
            "Av. Principal, 100", municipioHospital, null);

        when(instituicaoRepository.findById(HEMOCENTRO)).thenReturn(Optional.of(hemocentro));
        when(instituicaoRepository.findById(HOSPITAL)).thenReturn(Optional.of(hospital));
    }

    // ---------- cenario 1: planejar distribuicao ----------

    @Test
    void requisicaoAlocadaRecebeRotaDoHemocentroAteOHospital() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        existemInstituicoes("Recife", "Caruaru");

        RotaResponse rota = service.planejar(REQUISICAO);

        assertEquals(REQUISICAO, rota.requisicaoId());
        assertEquals("HEMOPE", rota.origem().instituicao());
        assertEquals("Recife", rota.origem().municipio());
        assertEquals("Hospital Regional", rota.destino().instituicao());
        assertEquals("Caruaru", rota.destino().municipio());

        List<String> locais = rota.locais();
        assertEquals("Recife", locais.get(0));
        assertEquals("Caruaru", locais.get(locais.size() - 1));
        assertTrue(rota.distanciaKm() > 0);
    }

    // municipio vem de texto livre no cadastro; a resposta devolve o nome oficial do mapa.
    @Test
    void municipioDigitadoSemAcentoEncontraONomeOficial() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        existemInstituicoes("RECIFE", "jaboatao dos guararapes");

        RotaResponse rota = service.planejar(REQUISICAO);

        assertEquals("Recife", rota.origem().municipio());
        assertEquals("Jaboatão dos Guararapes", rota.destino().municipio());
    }

    // ---------- cenario 2: requisicao que ainda nao pode ser distribuida ----------

    @ParameterizedTest
    @EnumSource(value = StatusRequisicao.class, names = "ALOCADA", mode = EnumSource.Mode.EXCLUDE)
    void requisicaoQueNaoEstaAlocadaNaoTemRota(StatusRequisicao status) {
        existeRequisicao(status);

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.planejar(REQUISICAO));
        assertEquals("transicao-invalida", erro.getCodigo());
    }

    // ---------- erros ----------

    @Test
    void requisicaoInexistenteRetorna404() {
        when(requisicaoRepository.findById(REQUISICAO)).thenReturn(Optional.empty());

        NaoEncontradoException erro = assertThrows(NaoEncontradoException.class,
            () -> service.planejar(REQUISICAO));
        assertEquals("Requisição não encontrada", erro.getMessage());
    }

    @Test
    void instituicaoInexistenteRetorna404() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        when(instituicaoRepository.findById(HEMOCENTRO)).thenReturn(Optional.empty());

        NaoEncontradoException erro = assertThrows(NaoEncontradoException.class,
            () -> service.planejar(REQUISICAO));
        assertEquals("instituicao-nao-encontrada", erro.getCodigo());
    }

    @Test
    void municipioForaDoMapaRetorna422ComONomeDoMunicipio() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        existemInstituicoes("Recife", "Manaus");

        NaoProcessavelException erro = assertThrows(NaoProcessavelException.class,
            () -> service.planejar(REQUISICAO));
        assertEquals("municipio-fora-do-mapa", erro.getCodigo());
        assertTrue(erro.getMessage().contains("Manaus"));
    }

    // a tela desenha a rota com a distancia ate cada parada (km 0 na origem, total no destino)
    @Test
    void rotaTrazADistanciaAcumuladaAteCadaLocal() {
        existeRequisicao(StatusRequisicao.ALOCADA);
        existemInstituicoes("Recife", "Caruaru");

        RotaResponse rota = service.planejar(REQUISICAO);

        // Recife -> Jaboatao -> Vitoria de Santo Antao -> Gravata -> Caruaru
        assertEquals(List.of(0.0, 18.0, 58.0, 93.0, 143.0), rota.kmAcumulado());
        assertEquals(rota.locais().size(), rota.kmAcumulado().size());
    }
}
