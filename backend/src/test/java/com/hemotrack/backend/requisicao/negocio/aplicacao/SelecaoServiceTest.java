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
import com.hemotrack.backend.estoque.dados.BolsaRepository;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsasDoEstoque;
import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.hemotrack.backend.compartilhado.excecoes.DadosInvalidosException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoProcessavelException;

@ExtendWith(MockitoExtension.class)
class SelecaoServiceTest {

    private static final Long HEMOCENTRO = 7L;

    @Mock
    private RequisicaoRepository requisicaoRepository;

    @Mock
    private BolsaRepository bolsaRepository;

    // relogio fixo: o "hoje" do teste e sempre 01/12/2026 (o mesmo dia do cenario Gherkin da B.3),
    // nao importa em que dia a esteira rode.
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final Clock RELOGIO = Clock.fixed(HOJE.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    private SelecaoService service;

    private long proximoId = 1;

    @BeforeEach
    void criarService() {
        // o Estoque de verdade sobre o repositorio falso: o teste continua controlando as bolsas
        service = new SelecaoService(requisicaoRepository, new BolsasDoEstoque(bolsaRepository), RELOGIO);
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

    private Bolsa bolsa(TipoHemocomponente tipo, TipoABO abo, FatorRh rh, int diasParaVencer, double volumeMl) {
        Bolsa h = new Bolsa();
        h.setTipo(tipo);
        h.setAbo(abo);
        h.setRh(rh);
        h.setInstituicaoAtualId(HEMOCENTRO);
        h.setVolumeMl(volumeMl);
        h.setDataValidade(HOJE.plusDays(diasParaVencer));
        ReflectionTestUtils.setField(h, "id", proximoId++); // no banco o id e gerado; aqui damos um
        return h;
    }

    private Bolsa hemacias(TipoABO abo, FatorRh rh, int diasParaVencer) {
        return bolsa(TipoHemocomponente.HEMACIAS, abo, rh, diasParaVencer, 300);
    }

    private void estoqueDoHemocentro(List<Bolsa> bolsas) {
        when(bolsaRepository.findByInstituicaoAtualIdAndStatus(HEMOCENTRO, StatusHemocomponente.DISPONIVEL))
            .thenReturn(bolsas);
    }

    // ---------- listarCompativeis ----------

    @Test
    void listarCompativeis_naoApresentaIncompativelNemOutroTipo() {
        Bolsa oNegativo = hemacias(TipoABO.O, FatorRh.NEGATIVO, 10);
        Bolsa bPositivo = hemacias(TipoABO.B, FatorRh.POSITIVO, 10);
        Bolsa plasmaA = bolsa(TipoHemocomponente.PLASMA, TipoABO.A, FatorRh.POSITIVO, 10, 200);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        estoqueDoHemocentro(List.of(oNegativo, bPositivo, plasmaA));

        assertEquals(BolsaDoEstoque.de(List.of(oNegativo)), service.listarCompativeis(1L, null));
    }

    @Test
    void listarCompativeis_naoApresentaVencida() {
        Bolsa vencida = hemacias(TipoABO.A, FatorRh.POSITIVO, -1);
        Bolsa valida = hemacias(TipoABO.A, FatorRh.POSITIVO, 5);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        estoqueDoHemocentro(List.of(vencida, valida));

        assertEquals(BolsaDoEstoque.de(List.of(valida)), service.listarCompativeis(1L, null));
    }

    @Test
    void listarCompativeis_priorizaValidadeMaisProxima() {
        Bolsa vence20 = hemacias(TipoABO.A, FatorRh.POSITIVO, 20);
        Bolsa vence3 = hemacias(TipoABO.O, FatorRh.NEGATIVO, 3);
        Bolsa vence10 = hemacias(TipoABO.A, FatorRh.NEGATIVO, 10);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        estoqueDoHemocentro(List.of(vence20, vence3, vence10));

        assertEquals(BolsaDoEstoque.de(List.of(vence3, vence10, vence20)), service.listarCompativeis(1L, null));
    }

        @Test
    void listarCompativeis_requisicaoAberta_usaHemocentroInformado() {
        Bolsa valida = hemacias(TipoABO.A, FatorRh.POSITIVO, 10);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAberta(300)));
        estoqueDoHemocentro(List.of(valida));

        assertEquals(BolsaDoEstoque.de(List.of(valida)), service.listarCompativeis(1L, HEMOCENTRO));
    }

    @Test
    void listarCompativeis_requisicaoAbertaSemHemocentro_dadosInvalidos() {
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAberta(300)));

        assertThrows(DadosInvalidosException.class, () -> service.listarCompativeis(1L, null));
    }

    @Test
    void listarCompativeis_requisicaoAceita_usaHemocentroDaRequisicaoENaoOInformado() {
        Bolsa valida = hemacias(TipoABO.A, FatorRh.POSITIVO, 10);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        // so o estoque do HEMOCENTRO tem bolsa: se o service usasse o 99, a lista viria vazia
        estoqueDoHemocentro(List.of(valida));

        assertEquals(BolsaDoEstoque.de(List.of(valida)), service.listarCompativeis(1L, 99L));
    }

    @Test
    void listarCompativeis_requisicaoRecusada_conflito() {
        Requisicao recusada = RequisicaoDeTeste.levarPara(requisicaoAberta(300), StatusRequisicao.RECUSADA, HEMOCENTRO);
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(recusada));

        assertThrows(ConflitoException.class, () -> service.listarCompativeis(1L, HEMOCENTRO));
    }

    // ---------- aceitar (HU05, #65) ----------
    // o service soma o volume das bolsas compativeis (o mesmo filtro da lista) e a raiz decide.

    @Test
    void aceitar_estoqueCobre_salvaAceitaComHemocentro() {
        Requisicao aberta = requisicaoAberta(300);
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(aberta));
        estoqueDoHemocentro(List.of(hemacias(TipoABO.A, FatorRh.POSITIVO, 10)));
        when(requisicaoRepository.save(any(Requisicao.class))).thenAnswer(inv -> inv.getArgument(0));

        Requisicao resultado = service.aceitar(1L, HEMOCENTRO);

        assertEquals(StatusRequisicao.ACEITA, resultado.getStatus());
        assertEquals(HEMOCENTRO, resultado.getHemocentroId());
        verify(requisicaoRepository).save(aberta);
    }

    // o cenario do issue #65: 900 ml de hemacias sem nenhuma bolsa compativel
    @Test
    void aceitar_semBolsaCompativel_naoProcessavelENaoSalva() {
        Requisicao aberta = requisicaoAberta(900);
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(aberta));
        estoqueDoHemocentro(List.of());

        assertThrows(NaoProcessavelException.class, () -> service.aceitar(1L, HEMOCENTRO));
        assertEquals(StatusRequisicao.ABERTA, aberta.getStatus());
        verify(requisicaoRepository, never()).save(any());
    }

    @Test
    void aceitar_somaDeVariasBolsasCobre_aceita() {
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAberta(900)));
        estoqueDoHemocentro(List.of(
            bolsa(TipoHemocomponente.HEMACIAS, TipoABO.A, FatorRh.POSITIVO, 10, 450),
            bolsa(TipoHemocomponente.HEMACIAS, TipoABO.O, FatorRh.NEGATIVO, 10, 450)));
        when(requisicaoRepository.save(any(Requisicao.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(StatusRequisicao.ACEITA, service.aceitar(1L, HEMOCENTRO).getStatus());
    }

    // so a bolsa valida conta (300 ml): a que vence hoje, a incompativel e a de outro tipo ficam fora da soma
    @Test
    void aceitar_soSomaBolsasQueServem_bloqueia() {
        Requisicao aberta = requisicaoAberta(600);
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(aberta));
        estoqueDoHemocentro(List.of(
            hemacias(TipoABO.A, FatorRh.POSITIVO, 10),
            hemacias(TipoABO.A, FatorRh.POSITIVO, 0),
            hemacias(TipoABO.B, FatorRh.POSITIVO, 10),
            bolsa(TipoHemocomponente.PLASMA, TipoABO.A, FatorRh.POSITIVO, 10, 300)));

        NaoProcessavelException erro = assertThrows(NaoProcessavelException.class,
            () -> service.aceitar(1L, HEMOCENTRO));
        assertEquals("Estoque compatível insuficiente: 300.0 ml disponíveis para 600.0 ml pedidos",
            erro.getMessage());
        assertEquals(StatusRequisicao.ABERTA, aberta.getStatus());
    }

    @Test
    void aceitar_requisicaoJaAceita_conflitoENaoSalva() {
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));

        ConflitoException erro = assertThrows(ConflitoException.class, () -> service.aceitar(1L, 99L));
        assertEquals("Requisição não está aberta", erro.getMessage());
        verify(requisicaoRepository, never()).save(any());
    }

    @Test
    void aceitar_requisicaoInexistente_naoEncontrada() {
        when(requisicaoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NaoEncontradoException.class, () -> service.aceitar(1L, HEMOCENTRO));
    }

    // ---------- alocar ----------

    @Test
    void alocar_reservaBolsasEMarcaRequisicaoAlocada() {
        Bolsa b1 = hemacias(TipoABO.A, FatorRh.POSITIVO, 10);
        Bolsa b2 = hemacias(TipoABO.O, FatorRh.NEGATIVO, 5);
        List<Long> ids = List.of(10L, 11L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(500)));
        when(bolsaRepository.findAllById(ids)).thenReturn(List.of(b1, b2));
        when(requisicaoRepository.save(any(Requisicao.class))).thenAnswer(inv -> inv.getArgument(0));

        Requisicao resultado = service.alocar(1L, ids);

        assertEquals(StatusRequisicao.ALOCADA, resultado.getStatus());
        assertEquals(StatusHemocomponente.RESERVADO, b1.getStatus());
        assertEquals(StatusHemocomponente.RESERVADO, b2.getStatus());
        assertEquals(1L, b1.getRequisicaoAlocadaId());
    }

    @Test
    void alocar_volumeInsuficiente_badRequestENaoReserva() {
        Bolsa b1 = hemacias(TipoABO.A, FatorRh.POSITIVO, 10); // 300 ml
        List<Long> ids = List.of(10L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(500)));
        when(bolsaRepository.findAllById(ids)).thenReturn(List.of(b1));

        RegraVioladaException erro = assertThrows(RegraVioladaException.class,
            () -> service.alocar(1L, ids));
        assertEquals("Volume selecionado (300.0 ml) não atende ao solicitado (500.0 ml)", erro.getMessage());
        assertEquals(StatusHemocomponente.DISPONIVEL, b1.getStatus());
    }

    @Test
    void alocar_bolsaJaReservada_conflito() {
        Bolsa reservada = hemacias(TipoABO.A, FatorRh.POSITIVO, 10);
        reservada.setStatus(StatusHemocomponente.RESERVADO);
        List<Long> ids = List.of(10L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        when(bolsaRepository.findAllById(ids)).thenReturn(List.of(reservada));

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.alocar(1L, ids));
        assertEquals("bolsa-nao-serve", erro.getCodigo());
    }

    // CA2 da HU06 (cenario Gherkin da B.3): a bolsa vence no proprio dia da validade,
    // e o "hoje" e o do relogio da aplicacao, nao o do computador.
    @Test
    void alocar_bolsaQueVenceHoje_conflitoENaoReserva() {
        Bolsa venceHoje = hemacias(TipoABO.A, FatorRh.POSITIVO, 0);
        List<Long> ids = List.of(10L);

        when(requisicaoRepository.findById(1L)).thenReturn(Optional.of(requisicaoAceita(300)));
        when(bolsaRepository.findAllById(ids)).thenReturn(List.of(venceHoje));

        ConflitoException erro = assertThrows(ConflitoException.class,
            () -> service.alocar(1L, ids));
        assertEquals("bolsa-nao-serve", erro.getCodigo());
        assertEquals(StatusHemocomponente.DISPONIVEL, venceHoje.getStatus());
    }
}
