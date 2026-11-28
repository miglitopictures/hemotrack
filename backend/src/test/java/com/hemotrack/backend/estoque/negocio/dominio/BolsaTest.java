package com.hemotrack.backend.estoque.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;

/**
 * Agregado Bolsa (Estoque), sem Spring: validade e o ciclo reservar -> despachar -> entregar.
 */
class BolsaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 10, 27);
    private static final Long REQUISICAO = 1L;
    private static final Long HEMOCENTRO = 7L;
    private static final Long HOSPITAL = 3L;

    private Bolsa comValidade(LocalDate dataValidade) {
        Bolsa b = new Bolsa();
        b.setInstituicaoAtualId(HEMOCENTRO);
        b.setDataValidade(dataValidade);
        return b;
    }

    private Bolsa disponivel() {
        return comValidade(HOJE.plusDays(10));
    }

    private Bolsa reservada() {
        Bolsa b = disponivel();
        b.reservarPara(REQUISICAO);
        return b;
    }

    // ---------- validade ----------

    @Test
    void nova_nasceDisponivelForaDeTransitoESemRequisicao() {
        Bolsa b = new Bolsa();
        assertEquals(StatusHemocomponente.DISPONIVEL, b.getStatus());
        assertFalse(b.isEmTransito());
        assertNull(b.getRequisicaoAlocadaId());
    }

    @Test
    void estaVencida_noDiaDaValidade() {
        assertTrue(comValidade(HOJE).estaVencida(HOJE));
    }

    @Test
    void estaVencida_falsoAntesDaValidade() {
        assertFalse(comValidade(HOJE.plusDays(1)).estaVencida(HOJE));
    }

    @Test
    void estaDisponivel_verdadeiroSeDisponivelENaoVencida() {
        assertTrue(disponivel().estaDisponivel(HOJE));
    }

    @Test
    void estaDisponivel_falsoSeReservada() {
        assertFalse(reservada().estaDisponivel(HOJE));
    }

    @Test
    void estaDisponivel_falsoSeVencida() {
        assertFalse(comValidade(HOJE.minusDays(1)).estaDisponivel(HOJE));
    }

    // ---------- reservar (HU06) ----------

    @Test
    void reservarPara_ficaReservadaParaARequisicao() {
        Bolsa b = reservada();
        assertEquals(StatusHemocomponente.RESERVADO, b.getStatus());
        assertEquals(REQUISICAO, b.getRequisicaoAlocadaId());
    }

    @Test
    void reservarPara_bolsaJaReservada_conflitoENaoTrocaARequisicao() {
        Bolsa b = reservada();

        ConflitoException erro = assertThrows(ConflitoException.class, () -> b.reservarPara(99L));
        assertEquals("bolsa-nao-serve", erro.getCodigo());
        assertEquals(REQUISICAO, b.getRequisicaoAlocadaId());
    }

    @Test
    void reservarPara_bolsaDescartada_conflito() {
        Bolsa b = disponivel();
        b.setStatus(StatusHemocomponente.DESCARTADO);

        assertThrows(ConflitoException.class, () -> b.reservarPara(REQUISICAO));
        assertNull(b.getRequisicaoAlocadaId());
    }

    // ---------- despachar e entregar (HU08) ----------

    @Test
    void despachar_bolsaReservadaFicaEmTransito() {
        Bolsa b = reservada();
        b.despachar();
        assertTrue(b.isEmTransito());
    }

    @Test
    void despachar_bolsaNaoReservada_conflito() {
        Bolsa b = disponivel();

        ConflitoException erro = assertThrows(ConflitoException.class, b::despachar);
        assertEquals("transicao-invalida", erro.getCodigo());
        assertFalse(b.isEmTransito());
    }

    @Test
    void entregarEm_vaiParaOHospitalSaiDeTransitoEContinuaReservada() {
        Bolsa b = reservada();
        b.despachar();

        b.entregarEm(HOSPITAL);

        assertFalse(b.isEmTransito());
        assertEquals(HOSPITAL, b.getInstituicaoAtualId());
        assertEquals(StatusHemocomponente.RESERVADO, b.getStatus());
    }

    @Test
    void entregarEm_bolsaNaoReservada_conflitoENaoMuda() {
        Bolsa b = disponivel();

        assertThrows(ConflitoException.class, () -> b.entregarEm(HOSPITAL));
        assertEquals(HEMOCENTRO, b.getInstituicaoAtualId());
    }
}
