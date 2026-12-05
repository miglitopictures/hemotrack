package com.hemotrack.backend.estoque.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EstoqueIndexadoTest {

    record BolsaTeste(long id, int validadeDias) {
    }

    private static final Comparator<BolsaTeste> POR_VALIDADE = Comparator.comparingInt(BolsaTeste::validadeDias);

    private EstoqueIndexado<BolsaTeste> estoque;

    @BeforeEach
    void setUp() {
        estoque = new EstoqueIndexado<>(8, BolsaTeste::id, POR_VALIDADE);
    }

    private static List<Long> ids(List<BolsaTeste> bolsas) {
        return bolsas.stream().map(BolsaTeste::id).toList();
    }

    @Nested
    @DisplayName("criação")
    class Criacao {

        @Test
        void estoqueNovoFicaVazio() {
            assertTrue(estoque.estaVazio());
            assertEquals(0, estoque.tamanho());
            assertTrue(estoque.listar().isEmpty());
        }

        @Test
        void parametrosInvalidosLancamExcecao() {
            assertThrows(NullPointerException.class, () -> new EstoqueIndexado<BolsaTeste>(8, null, POR_VALIDADE));
            assertThrows(NullPointerException.class, () -> new EstoqueIndexado<>(8, BolsaTeste::id, null));
            assertThrows(IllegalArgumentException.class, () -> new EstoqueIndexado<>(0, BolsaTeste::id, POR_VALIDADE));
        }
    }

    @Nested
    @DisplayName("inserir")
    class Inserir {

        @Test
        void inserirColocaNaListaEmOrdemENoIndice() {
            assertTrue(estoque.inserir(new BolsaTeste(1, 30)));
            assertTrue(estoque.inserir(new BolsaTeste(2, 10)));
            assertTrue(estoque.inserir(new BolsaTeste(3, 20)));

            assertEquals(3, estoque.tamanho());
            assertEquals(List.of(2L, 3L, 1L), ids(estoque.listar()));
            long encontrada = estoque.buscarPorId(3).map(BolsaTeste::id).orElse(-1L);
            assertEquals(3, encontrada);
        }

        @Test
        void inserirIdDuplicadoNaoAlteraNada() {
            estoque.inserir(new BolsaTeste(1, 10));

            assertFalse(estoque.inserir(new BolsaTeste(1, 5)));
            assertEquals(1, estoque.tamanho());
            int validade = estoque.buscarPorId(1).map(BolsaTeste::validadeDias).orElse(-1);
            assertEquals(10, validade);
        }

        @Test
        void inserirIdDuplicadoComValidadeMaiorNaoAlteraNada() {
            estoque.inserir(new BolsaTeste(1, 10));
            estoque.inserir(new BolsaTeste(2, 15));

            assertFalse(estoque.inserir(new BolsaTeste(1, 30)));
            assertEquals(2, estoque.tamanho());
            assertEquals(List.of(1L, 2L), ids(estoque.listar()));
            int validade = estoque.buscarPorId(1).map(BolsaTeste::validadeDias).orElse(-1);
            assertEquals(10, validade);
        }

        @Test
        void inserirNuloLancaExcecao() {
            assertThrows(NullPointerException.class, () -> estoque.inserir(null));
            assertEquals(0, estoque.tamanho());
        }
    }

    @Nested
    @DisplayName("buscarPorId")
    class BuscarPorId {

        @Test
        void buscarExistenteDevolveAMesmaReferencia() {
            BolsaTeste bolsa = new BolsaTeste(7, 12);
            estoque.inserir(bolsa);

            assertSame(bolsa, estoque.buscarPorId(7).orElse(null));
        }

        @Test
        void buscarInexistenteRetornaVazio() {
            estoque.inserir(new BolsaTeste(7, 12));

            assertTrue(estoque.buscarPorId(99).isEmpty());
        }
    }

    @Nested
    @DisplayName("remover")
    class Remover {

        @Test
        void removerTiraDaListaEDoIndice() {
            estoque.inserir(new BolsaTeste(1, 10));
            estoque.inserir(new BolsaTeste(2, 20));
            estoque.inserir(new BolsaTeste(3, 30));

            long removida = estoque.remover(2).map(BolsaTeste::id).orElse(-1L);
            assertEquals(2, removida);
            assertEquals(2, estoque.tamanho());
            assertTrue(estoque.buscarPorId(2).isEmpty());
            assertEquals(List.of(1L, 3L), ids(estoque.listar()));
        }

        @Test
        void removerInexistenteNaoAlteraNada() {
            estoque.inserir(new BolsaTeste(1, 10));

            assertTrue(estoque.remover(99).isEmpty());
            assertEquals(1, estoque.tamanho());
            assertEquals(List.of(1L), ids(estoque.listar()));
        }
    }

    @Nested
    @DisplayName("sincronia entre lista e índice")
    class Sincronia {

        @Test
        void listaEIndiceContinuamSincronizados() {
            EstoqueIndexado<BolsaTeste> grande = new EstoqueIndexado<>(4, BolsaTeste::id, POR_VALIDADE);

            for (long id = 1; id <= 200; id++) {
                grande.inserir(new BolsaTeste(id, (int) ((id * 13) % 50) + 1));
            }
            for (long id = 2; id <= 200; id += 2) {
                grande.remover(id);
            }

            List<BolsaTeste> emOrdem = grande.listar();
            assertEquals(100, grande.tamanho());
            assertEquals(100, emOrdem.size());

            boolean sincronizado = true;
            for (int i = 0; i < emOrdem.size(); i++) {
                BolsaTeste atual = emOrdem.get(i);
                if (grande.buscarPorId(atual.id()).orElse(null) != atual) {
                    sincronizado = false;
                }
                if (i > 0 && emOrdem.get(i - 1).validadeDias() > atual.validadeDias()) {
                    sincronizado = false;
                }
            }
            for (long id = 2; id <= 200; id += 2) {
                if (grande.buscarPorId(id).isPresent()) {
                    sincronizado = false;
                }
            }
            assertTrue(sincronizado);
        }
    }

    @Nested
    @DisplayName("limpar")
    class Limpar {

        @Test
        void limparEsvaziaListaEIndice() {
            estoque.inserir(new BolsaTeste(1, 10));
            estoque.inserir(new BolsaTeste(2, 20));

            estoque.limpar();

            assertTrue(estoque.estaVazio());
            assertTrue(estoque.listar().isEmpty());
            assertTrue(estoque.buscarPorId(1).isEmpty());
            assertTrue(estoque.inserir(new BolsaTeste(1, 5)));
        }
    }
}
