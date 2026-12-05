package com.hemotrack.backend.estoque.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class IndiceHashEstoqueTest {

    record BolsaTeste(long id, int validadeDias) {
    }

    private static List<Long> chavesQueColidem(IndiceHashEstoque<BolsaTeste> indice, int quantas) {
        int alvo = indice.indice(1);
        List<Long> chaves = new ArrayList<>();
        for (long chave = 1; chave < 100_000 && chaves.size() < quantas; chave++) {
            if (indice.indice(chave) == alvo) {
                chaves.add(chave);
            }
        }
        return chaves;
    }

    @Nested
    @DisplayName("criação")
    class Criacao {

        @Test
        void novoIndiceComCapacidade() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);

            assertEquals(8, indice.capacidade());
            assertEquals(0, indice.tamanho());
        }

        @Test
        void capacidadeInvalidaLancaExcecao() {
            assertThrows(IllegalArgumentException.class, () -> new IndiceHashEstoque<BolsaTeste>(0));
            assertThrows(IllegalArgumentException.class, () -> new IndiceHashEstoque<BolsaTeste>(-1));
        }
    }

    @Nested
    @DisplayName("função de hash")
    class FuncaoDeHash {

        @Test
        void indiceFicaDentroDaCapacidadeEEDeterministico() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(16);

            boolean dentro = true;
            boolean igual = true;
            for (long chave = -50; chave <= 1000; chave++) {
                int posicao = indice.indice(chave);
                if (posicao < 0 || posicao >= indice.capacidade()) {
                    dentro = false;
                }
                if (posicao != indice.indice(chave)) {
                    igual = false;
                }
            }

            assertTrue(dentro);
            assertTrue(igual);
        }

        @Test
        void mesmoIndiceQueAVersaoEmC() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(16);

            assertEquals(6, indice.indice(1));
            assertEquals(13, indice.indice(2));
            assertEquals(4, indice.indice(3));
            assertEquals(4, indice.indice(42));
            assertEquals(2, indice.indice(1001));
            assertEquals(10, indice.indice(-7));
        }
    }

    @Nested
    @DisplayName("inserir e buscar")
    class InserirEBuscar {

        @Test
        void inserirEBuscar() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);
            BolsaTeste bolsa1 = new BolsaTeste(1, 10);
            BolsaTeste bolsa2 = new BolsaTeste(2, 20);

            assertTrue(indice.inserir(1, bolsa1));
            assertTrue(indice.inserir(2, bolsa2));

            assertEquals(2, indice.tamanho());
            assertSame(bolsa1, indice.buscar(1).orElse(null));
            assertSame(bolsa2, indice.buscar(2).orElse(null));
        }

        @Test
        void buscarInexistenteRetornaVazio() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);
            indice.inserir(1, new BolsaTeste(1, 10));

            assertTrue(indice.buscar(99).isEmpty());
        }

        @Test
        void inserirChaveDuplicadaRetornaFalse() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);
            BolsaTeste original = new BolsaTeste(1, 10);
            indice.inserir(1, original);

            assertFalse(indice.inserir(1, new BolsaTeste(1, 30)));
            assertEquals(1, indice.tamanho());
            assertSame(original, indice.buscar(1).orElse(null));
        }

        @Test
        void inserirElementoNuloLancaExcecao() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);

            assertThrows(NullPointerException.class, () -> indice.inserir(1, null));
            assertEquals(0, indice.tamanho());
        }

        @Test
        void chavesQueColidemSaoTodasEncontradas() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(64);
            List<Long> chaves = chavesQueColidem(indice, 3);
            assertEquals(3, chaves.size());

            List<BolsaTeste> bolsas = new ArrayList<>();
            for (long chave : chaves) {
                BolsaTeste bolsa = new BolsaTeste(chave, 10);
                bolsas.add(bolsa);
                assertTrue(indice.inserir(chave, bolsa));
            }
            for (int i = 0; i < 3; i++) {
                assertSame(bolsas.get(i), indice.buscar(chaves.get(i)).orElse(null));
            }

            assertTrue(indice.remover(chaves.get(1)));
            assertTrue(indice.buscar(chaves.get(1)).isEmpty());
            assertSame(bolsas.get(0), indice.buscar(chaves.get(0)).orElse(null));
            assertSame(bolsas.get(2), indice.buscar(chaves.get(2)).orElse(null));

            assertTrue(indice.remover(chaves.get(2)));
            assertTrue(indice.buscar(chaves.get(2)).isEmpty());
            assertSame(bolsas.get(0), indice.buscar(chaves.get(0)).orElse(null));
            assertTrue(indice.remover(chaves.get(0)));
            assertEquals(0, indice.tamanho());
        }
    }

    @Nested
    @DisplayName("remover")
    class Remover {

        @Test
        void removerExistenteEInexistente() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);
            indice.inserir(1, new BolsaTeste(1, 10));

            assertFalse(indice.remover(99));
            assertEquals(1, indice.tamanho());
            assertTrue(indice.remover(1));
            assertEquals(0, indice.tamanho());
            assertTrue(indice.buscar(1).isEmpty());
            assertFalse(indice.remover(1));
        }
    }

    @Nested
    @DisplayName("redimensionamento")
    class Redimensionamento {

        @Test
        void redimensionaAoPassarDoFatorDeCarga() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(4);
            List<BolsaTeste> bolsas = new ArrayList<>();

            for (long id = 1; id <= 100; id++) {
                BolsaTeste bolsa = new BolsaTeste(id, 10);
                bolsas.add(bolsa);
                indice.inserir(id, bolsa);
            }

            assertEquals(100, indice.tamanho());
            assertTrue(indice.capacidade() > 4);
            assertTrue((double) indice.tamanho() / indice.capacidade() <= 0.75);

            boolean todasEncontradas = true;
            for (int i = 0; i < 100; i++) {
                if (indice.buscar(i + 1).orElse(null) != bolsas.get(i)) {
                    todasEncontradas = false;
                }
            }
            assertTrue(todasEncontradas);
        }
    }

    @Nested
    @DisplayName("limpar")
    class Limpar {

        @Test
        void limparEsvaziaEPermiteReuso() {
            IndiceHashEstoque<BolsaTeste> indice = new IndiceHashEstoque<>(8);
            indice.inserir(1, new BolsaTeste(1, 10));
            indice.inserir(2, new BolsaTeste(2, 20));

            indice.limpar();
            assertEquals(0, indice.tamanho());
            assertTrue(indice.buscar(1).isEmpty());

            assertTrue(indice.inserir(3, new BolsaTeste(3, 30)));
            assertEquals(1, indice.tamanho());
        }
    }
}
