package com.hemotrack.backend.estoque.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes.Operacao;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes.TipoOperacao;

class HistoricoOperacoesTest {

    record BolsaTeste(long id, int validadeDias) {
    }

    private static final Comparator<BolsaTeste> POR_VALIDADE = Comparator.comparingInt(BolsaTeste::validadeDias);

    private HistoricoOperacoes<BolsaTeste> historico;
    private EstoqueIndexado<BolsaTeste> estoque;

    @BeforeEach
    void setUp() {
        historico = new HistoricoOperacoes<>(BolsaTeste::id);
        estoque = new EstoqueIndexado<>(8, BolsaTeste::id, POR_VALIDADE);
    }

    private static List<Long> ids(List<BolsaTeste> bolsas) {
        return bolsas.stream().map(BolsaTeste::id).toList();
    }

    private static long idDoTopo(HistoricoOperacoes<BolsaTeste> historico) {
        return historico.topo().orElseThrow().elemento().id();
    }

    @Nested
    @DisplayName("pilha")
    class Pilha {

        @Test
        void historicoNovoFicaVazio() {
            assertTrue(historico.estaVazio());
            assertEquals(0, historico.tamanho());
            assertTrue(historico.topo().isEmpty());
        }

        @Test
        void registrarColocaNoTopo() {
            historico.registrar(Operacao.entrada(new BolsaTeste(1, 10)));
            assertEquals(1, historico.tamanho());
            assertEquals(1L, idDoTopo(historico));

            historico.registrar(Operacao.saida(new BolsaTeste(2, 20)));
            assertEquals(2, historico.tamanho());
            assertEquals(2L, idDoTopo(historico));
            assertFalse(historico.estaVazio());
        }

        @Test
        void desempilhaNaOrdemInversa() {
            for (long id = 1; id <= 3; id++) {
                historico.registrar(Operacao.entrada(new BolsaTeste(id, 10)));
            }

            for (long id = 3; id >= 1; id--) {
                long esperado = id;
                long obtido = historico.desempilhar().orElseThrow().elemento().id();
                assertEquals(esperado, obtido);
            }
            assertTrue(historico.estaVazio());
            assertEquals(0, historico.tamanho());
        }

        @Test
        void topoNaoRemove() {
            historico.registrar(Operacao.alocacao(new BolsaTeste(7, 10), 5001));

            Operacao<BolsaTeste> topo = historico.topo().orElseThrow();
            assertEquals(TipoOperacao.ALOCACAO, topo.tipo());
            assertEquals(7L, topo.elemento().id());
            assertEquals(1, historico.tamanho());
        }

        @Test
        void guardaOsDadosDaOperacao() {
            historico.registrar(Operacao.alocacao(new BolsaTeste(7, 10), 5001));
            historico.registrar(Operacao.saida(new BolsaTeste(8, 10)));

            Operacao<BolsaTeste> saida = historico.desempilhar().orElseThrow();
            assertEquals(TipoOperacao.SAIDA, saida.tipo());
            assertEquals(null, saida.requisicaoId());

            Operacao<BolsaTeste> alocacao = historico.desempilhar().orElseThrow();
            assertEquals(TipoOperacao.ALOCACAO, alocacao.tipo());
            Long requisicaoEsperada = 5001L;
            assertEquals(requisicaoEsperada, alocacao.requisicaoId());
        }

        @Test
        void vazioRetornaOptionalVazio() {
            assertTrue(historico.topo().isEmpty());
            assertTrue(historico.desempilhar().isEmpty());
            assertEquals(0, historico.tamanho());
        }

        @Test
        void parametrosNulosLancamExcecao() {
            assertThrows(NullPointerException.class, () -> new HistoricoOperacoes<BolsaTeste>(null));
            assertThrows(NullPointerException.class, () -> historico.registrar(null));
            assertThrows(NullPointerException.class, () -> historico.desfazer(null));
            assertThrows(NullPointerException.class, () -> new Operacao<BolsaTeste>(null, new BolsaTeste(1, 10), null));
            assertThrows(NullPointerException.class, () -> Operacao.entrada(null));
        }

        @Test
        void limparEsvaziaEPermiteReuso() {
            for (long id = 1; id <= 5; id++) {
                historico.registrar(Operacao.entrada(new BolsaTeste(id, 10)));
            }

            historico.limpar();
            assertTrue(historico.estaVazio());
            assertEquals(0, historico.tamanho());
            assertTrue(historico.topo().isEmpty());

            historico.registrar(Operacao.saida(new BolsaTeste(9, 10)));
            assertEquals(1, historico.tamanho());
            assertEquals(9L, idDoTopo(historico));
        }

        @Test
        void suportaMuitasOperacoes() {
            for (long id = 1; id <= 1000; id++) {
                historico.registrar(Operacao.entrada(new BolsaTeste(id, 10)));
            }
            assertEquals(1000, historico.tamanho());

            boolean emOrdem = true;
            for (long id = 1000; id >= 1; id--) {
                if (historico.desempilhar().orElseThrow().elemento().id() != id) {
                    emOrdem = false;
                }
            }
            assertTrue(emOrdem);
            assertTrue(historico.estaVazio());
        }
    }

    @Nested
    @DisplayName("desfazer")
    class Desfazer {

        @Test
        void desfazerEntradaRemoveDoEstoque() {
            BolsaTeste bolsa = new BolsaTeste(1, 10);
            estoque.inserir(bolsa);
            historico.registrar(Operacao.entrada(bolsa));

            assertTrue(historico.desfazer(estoque));
            assertTrue(estoque.estaVazio());
            assertTrue(estoque.buscarPorId(1).isEmpty());
            assertTrue(historico.estaVazio());
        }

        @Test
        void desfazerSaidaDevolveNaPosicaoFefo() {
            estoque.inserir(new BolsaTeste(1, 10));
            estoque.inserir(new BolsaTeste(2, 20));
            estoque.inserir(new BolsaTeste(3, 30));

            BolsaTeste retirada = estoque.remover(2).orElseThrow();
            historico.registrar(Operacao.saida(retirada));

            assertTrue(historico.desfazer(estoque));
            assertEquals(List.of(1L, 2L, 3L), ids(estoque.listar()));
            assertTrue(estoque.buscarPorId(2).isPresent());
            assertTrue(historico.estaVazio());
        }

        @Test
        void desfazerAlocacaoDevolveAoEstoque() {
            estoque.inserir(new BolsaTeste(1, 10));
            estoque.inserir(new BolsaTeste(2, 30));

            BolsaTeste alocada = estoque.remover(1).orElseThrow();
            historico.registrar(Operacao.alocacao(alocada, 5001));

            assertTrue(historico.desfazer(estoque));
            assertEquals(List.of(1L, 2L), ids(estoque.listar()));
            assertTrue(estoque.buscarPorId(1).isPresent());
            assertTrue(historico.estaVazio());
        }

        @Test
        void desfazerVariasVezesVoltaAoEstadoInicial() {
            for (long id = 1; id <= 3; id++) {
                BolsaTeste bolsa = new BolsaTeste(id, (int) (id * 10));
                estoque.inserir(bolsa);
                historico.registrar(Operacao.entrada(bolsa));
            }

            assertTrue(historico.desfazer(estoque));
            assertEquals(List.of(1L, 2L), ids(estoque.listar()));
            assertTrue(estoque.buscarPorId(3).isEmpty());

            assertTrue(historico.desfazer(estoque));
            assertTrue(historico.desfazer(estoque));
            assertTrue(estoque.estaVazio());
            assertFalse(historico.desfazer(estoque));
        }

        @Test
        void desfazerQueFalhaMantemAOperacaoNaPilha() {
            estoque.inserir(new BolsaTeste(1, 10));

            historico.registrar(Operacao.saida(new BolsaTeste(1, 10)));
            assertFalse(historico.desfazer(estoque));
            assertEquals(1, historico.tamanho());
            assertEquals(1, estoque.tamanho());

            historico.limpar();
            historico.registrar(Operacao.entrada(new BolsaTeste(7, 10)));
            assertFalse(historico.desfazer(estoque));
            assertEquals(1, historico.tamanho());
            assertEquals(1, estoque.tamanho());
        }

        @Test
        void desfazerComHistoricoVazioRetornaFalse() {
            estoque.inserir(new BolsaTeste(1, 10));

            assertFalse(historico.desfazer(estoque));
            assertEquals(1, estoque.tamanho());
        }
    }
}