package com.hemotrack.backend.estoque.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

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
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.estoque.dados.HemocomponenteRepository;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;

/**
 * Interface publica do Estoque: os outros contextos leem e mudam bolsas so por aqui.
 */
@ExtendWith(MockitoExtension.class)
class BolsasDoEstoqueTest {

    private static final Long HEMOCENTRO = 7L;
    private static final Long HOSPITAL = 3L;
    private static final Long REQUISICAO = 1L;

    @Mock
    private HemocomponenteRepository repositorio;

    private BolsasDoEstoque estoque;

    @BeforeEach
    void montar() {
        estoque = new BolsasDoEstoque(repositorio);
    }

    private Hemocomponente bolsa(long id, StatusHemocomponente status) {
        Hemocomponente h = new Hemocomponente();
        ReflectionTestUtils.setField(h, "id", id);
        h.setCodigoBolsa("B" + id);
        h.setInstituicaoAtualId(HEMOCENTRO);
        h.setTipo(TipoHemocomponente.HEMACIAS);
        h.setAbo(TipoABO.O);
        h.setRh(FatorRh.NEGATIVO);
        h.setVolumeMl(300);
        h.setDataColeta(LocalDate.of(2026, 11, 20));
        h.setDataValidade(LocalDate.of(2026, 12, 20));
        h.setStatus(status);
        return h;
    }

    // o JSON de /compativeis e /bolsas sai deste record: os campos precisam ser os da entidade
    @Test
    void bolsaDoEstoque_copiaTodosOsCamposDaEntidade() {
        Hemocomponente h = bolsa(10, StatusHemocomponente.RESERVADO);
        h.setRequisicaoAlocadaId(REQUISICAO);
        h.setEmTransito(true);

        BolsaDoEstoque b = BolsaDoEstoque.de(h);

        assertEquals(10L, b.id());
        assertEquals("B10", b.codigoBolsa());
        assertEquals(HEMOCENTRO, b.instituicaoAtualId());
        assertEquals(REQUISICAO, b.requisicaoAlocadaId());
        assertEquals(TipoHemocomponente.HEMACIAS, b.tipo());
        assertEquals(TipoABO.O, b.abo());
        assertEquals(FatorRh.NEGATIVO, b.rh());
        assertEquals(300, b.volumeMl());
        assertEquals(LocalDate.of(2026, 12, 20), b.dataValidade());
        assertEquals(StatusHemocomponente.RESERVADO, b.status());
        assertTrue(b.emTransito());
    }

    @Test
    void livres_bolsaQueNaoExiste_naoEncontrada() {
        List<Long> ids = List.of(10L, 11L);
        when(repositorio.findAllById(ids)).thenReturn(List.of(bolsa(10, StatusHemocomponente.DISPONIVEL)));

        assertThrows(NaoEncontradoException.class, () -> estoque.livres(ids));
    }

    @Test
    void livres_bolsaJaReservada_conflito() {
        List<Long> ids = List.of(10L);
        when(repositorio.findAllById(ids)).thenReturn(List.of(bolsa(10, StatusHemocomponente.RESERVADO)));

        ConflitoException erro = assertThrows(ConflitoException.class, () -> estoque.livres(ids));
        assertEquals("bolsa-nao-serve", erro.getCodigo());
        assertEquals("Hemocomponente 10 não está disponível ou não é compatível", erro.getMessage());
    }

    @Test
    void reservar_marcaReservadaParaARequisicao() {
        Hemocomponente h = bolsa(10, StatusHemocomponente.DISPONIVEL);
        List<Long> ids = List.of(10L);
        when(repositorio.findAllById(ids)).thenReturn(List.of(h));

        estoque.reservar(ids, REQUISICAO);

        assertEquals(StatusHemocomponente.RESERVADO, h.getStatus());
        assertEquals(REQUISICAO, h.getRequisicaoAlocadaId());
        verify(repositorio).saveAll(List.of(h));
    }

    @Test
    void despacharLote_bolsasFicamEmTransito() {
        Hemocomponente h = bolsa(10, StatusHemocomponente.RESERVADO);
        when(repositorio.findByRequisicaoAlocadaId(REQUISICAO)).thenReturn(List.of(h));

        estoque.despacharLote(REQUISICAO);

        assertTrue(h.isEmTransito());
        verify(repositorio).saveAll(List.of(h));
    }

    @Test
    void entregarLote_bolsasVaoParaOHospitalEContinuamReservadas() {
        Hemocomponente h = bolsa(10, StatusHemocomponente.RESERVADO);
        h.setEmTransito(true);
        when(repositorio.findByRequisicaoAlocadaId(REQUISICAO)).thenReturn(List.of(h));

        estoque.entregarLote(REQUISICAO, HOSPITAL);

        assertFalse(h.isEmTransito());
        assertEquals(HOSPITAL, h.getInstituicaoAtualId());
        assertEquals(StatusHemocomponente.RESERVADO, h.getStatus());
        verify(repositorio).saveAll(List.of(h));
    }
}
