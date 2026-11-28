package com.hemotrack.backend.requisicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;
import com.hemotrack.backend.estoque.dados.HemocomponenteRepository;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsasDoEstoque;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

@ExtendWith(MockitoExtension.class)
class SelecaoServiceTest {

    private static final Long HEMOCENTRO = 7L;

    @Mock
    private RequisicaoRepository requisicaoRepository;

    @Mock
    private HemocomponenteRepository hemocomponenteRepository;

    // relogio fixo: o "hoje" do teste e sempre 01/12/2026 (o mesmo dia do cenario Gherkin da B.3),
    // nao importa em que dia a esteira rode.
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final Clock RELOGIO = Clock.fixed(HOJE.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    private SelecaoService service;

    private long proximoId = 1;

    @BeforeEach
    void criarService() {
        // o Estoque de verdade sobre o repositorio falso: o teste continua controlando as bolsas
        service = new SelecaoService(requisicaoRepository, new BolsasDoEstoque(hemocomponenteRepository), RELOGIO);
    }

    // ---------- montagem dos dados ----------

    // requisicao aceita de hemacias A+ pelo HEMOCENTRO.
    private Requisicao requisicaoAceita(double volumeMl) {
        Requisicao r = requisicaoAberta(volumeMl);
        return RequisicaoDeTeste.levarPara(r, StatusRequisicao.ACEITA, HEMOCENTRO);
    }

    private Requisicao requisicaoAberta(double volumeMl) {
        return RequisicaoDeTeste.aberta(1L, 10L, TipoHemocomponente.HEMACIAS,
                                        TipoABO.A, FatorRh.POSITIVO, volumeMl, Prioridade.NORMAL);
    }

    private Hemocomponente bolsa(TipoHemocomponente tipo, TipoABO abo, FatorRh rh, int diasParaVencer, double volumeMl) {
        Hemocomponente h = new Hemocomponente();
        h.setTipo(tipo);
        h.setAbo(abo);
        h.setRh(rh);
        h.setInstituicaoAtualId(HEMOCENTRO);
        h.setVolumeMl(volumeMl);
        h.setDataValidade(HOJE.plusDays(diasParaVencer));
        ReflectionTestUtils.setField(h, "id", proximoId++); // no banco o id e gerado; aqui damos um
        return h;
    }

    private Hemocomponente hemacias(TipoABO abo, FatorRh rh, int diasParaVencer) {
        return bolsa(TipoHemocomponente.HEMACIAS, abo, rh, diasParaVencer, 300);
    }

    private void estoqueDoHemocentro(List<Hemocomponente> bolsas) {
        when(hemocomponenteRepository.findByInstituicaoAtualIdAndStatus(HEMOCENTRO, StatusHemocomponente.DISPONIVEL))
            .thenReturn(bolsas);
    }

    // ---------- listarCompativeis ----------

    @Test
    void listarCompativeis_requisicaoAindaAberta_conflito() {
        Requisicao aberta = requisicaoAberta(300);
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(aberta));

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.listarCompativeis(1L));
        assertEquals("Requisição não está aceita", erro.getMessage());
    }

    @Test
    void listarCompativeis_naoApresentaIncompativelNemOutroTipo() {
        Hemocomponente oNegativo = hemacias(TipoABO.O, FatorRh.NEGATIVO, 10);
        Hemocomponente bPositivo = hemacias(TipoABO.B, FatorRh.POSITIVO, 10);
        Hemocomponente plasmaA = bolsa(TipoHemocomponente.PLASMA, TipoABO.A, FatorRh.POSITIVO, 10, 200);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        estoqueDoHemocentro(List.of(oNegativo, bPositivo, plasmaA));

        assertEquals(BolsaDoEstoque.de(List.of(oNegativo)), service.listarCompativeis(1L));
    }

    @Test
    void listarCompativeis_naoApresentaVencida() {
        Hemocomponente vencida = hemacias(TipoABO.A, FatorRh.POSITIVO, -1);
        Hemocomponente valida = hemacias(TipoABO.A, FatorRh.POSITIVO, 5);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        estoqueDoHemocentro(List.of(vencida, valida));

        assertEquals(BolsaDoEstoque.de(List.of(valida)), service.listarCompativeis(1L));
    }

    @Test
    void listarCompativeis_priorizaValidadeMaisProxima() {
        Hemocomponente vence20 = hemacias(TipoABO.A, FatorRh.POSITIVO, 20);
        Hemocomponente vence3 = hemacias(TipoABO.O, FatorRh.NEGATIVO, 3);
        Hemocomponente vence10 = hemacias(TipoABO.A, FatorRh.NEGATIVO, 10);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        estoqueDoHemocentro(List.of(vence20, vence3, vence10));

        assertEquals(BolsaDoEstoque.de(List.of(vence3, vence10, vence20)), service.listarCompativeis(1L));
    }

    // ---------- alocar ----------

    @Test
    void alocar_reservaBolsasEMarcaRequisicaoAlocada() {
        Hemocomponente b1 = hemacias(TipoABO.A, FatorRh.POSITIVO, 10);
        Hemocomponente b2 = hemacias(TipoABO.O, FatorRh.NEGATIVO, 5);
        List<Long> ids = List.of(10L, 11L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(500)));
        when(hemocomponenteRepository.findAllById(ids)).thenReturn(List.of(b1, b2));
        when(requisicaoRepository.save(any(Requisicao.class))).thenAnswer(inv -> inv.getArgument(0));

        Requisicao resultado = service.alocar(1L, ids);

        assertEquals(StatusRequisicao.ALOCADA, resultado.getStatus());
        assertEquals(StatusHemocomponente.RESERVADO, b1.getStatus());
        assertEquals(StatusHemocomponente.RESERVADO, b2.getStatus());
        assertEquals(1L, b1.getRequisicaoAlocadaId());
    }

    @Test
    void alocar_volumeInsuficiente_badRequestENaoReserva() {
        Hemocomponente b1 = hemacias(TipoABO.A, FatorRh.POSITIVO, 10); // 300 ml
        List<Long> ids = List.of(10L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(500)));
        when(hemocomponenteRepository.findAllById(ids)).thenReturn(List.of(b1));

        RegraVioladaException erro = assertThrows(RegraVioladaException.class,
            () -> service.alocar(1L, ids));
        assertEquals("Volume selecionado (300.0 ml) não atende ao solicitado (500.0 ml)", erro.getMessage());
        assertEquals(StatusHemocomponente.DISPONIVEL, b1.getStatus());
    }

    @Test
    void alocar_bolsaJaReservada_conflito() {
        Hemocomponente reservada = hemacias(TipoABO.A, FatorRh.POSITIVO, 10);
        reservada.setStatus(StatusHemocomponente.RESERVADO);
        List<Long> ids = List.of(10L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        when(hemocomponenteRepository.findAllById(ids)).thenReturn(List.of(reservada));

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.alocar(1L, ids));
        assertEquals("bolsa-nao-serve", erro.getCodigo());
    }

    // CA2 da HU06 (cenario Gherkin da B.3): a bolsa vence no proprio dia da validade,
    // e o "hoje" e o do relogio da aplicacao, nao o do computador.
    @Test
    void alocar_bolsaQueVenceHoje_conflitoENaoReserva() {
        Hemocomponente venceHoje = hemacias(TipoABO.A, FatorRh.POSITIVO, 0);
        List<Long> ids = List.of(10L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        when(hemocomponenteRepository.findAllById(ids)).thenReturn(List.of(venceHoje));

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.alocar(1L, ids));
        assertEquals("bolsa-nao-serve", erro.getCodigo());
        assertEquals(StatusHemocomponente.DISPONIVEL, venceHoje.getStatus());
    }
}
