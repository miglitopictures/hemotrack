/*
 * >>> ONDE COLOCAR ESTE ARQUIVO <<<
 *
 *   src/test/java/com/hemotrack/backend/estoque/negocio/aplicacao/ListaEstoqueTest.java
 *
 * Ele espelha src/main/java/com/hemotrack/backend/estoque/negocio/aplicacao/,
 * onde está ListaEstoque.java.
 */
package com.hemotrack.backend.estoque.negocio.aplicacao;

/*
 * >>> IMPORTAÇÕES <<<
 * ListaEstoque fica no mesmo pacote (com.hemotrack.backend.estoque.negocio.aplicacao),
 * por isso não precisa de import.
 *
 * Os imports abaixo são do JUnit 5, que já vem no Spring Boot pela
 * dependência spring-boot-starter-test.
 */
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Testes unitários da estrutura de dados ListaEstoque (lista encadeada em ordem FEFO).
 * Os cenários e nomes seguem os testes em C
 * (tests/test_lista_estoque.c), para mostrar que as duas versões se comportam igual.
 */
class ListaEstoqueTest {

    /*
     * Bolsa simplificada usada só nos testes, com os campos da struct Bolsa em C
     * que os testes precisam, incluindo a validade usada na ordem FEFO.
     * Assim o teste não depende da entidade da aplicação.
     * Se quiserem testar com a entidade real, troquem BolsaTeste por Bolsa
     * (import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;),
     * ajustando os construtores e os getters (id() -> getId()).
     */
    static final class BolsaTeste {
        private final long id;
        private final String tipoComponente;
        private final int validadeDias;
        private double volumeMl;

        BolsaTeste(long id, String tipoComponente, int validadeDias, double volumeMl) {
            this.id = id;
            this.tipoComponente = tipoComponente;
            this.validadeDias = validadeDias;
            this.volumeMl = volumeMl;
        }

        long id() { return id; }
        String tipoComponente() { return tipoComponente; }
        int validadeDias() { return validadeDias; }
        double volumeMl() { return volumeMl; }
        void setVolumeMl(double volumeMl) { this.volumeMl = volumeMl; }
    }

    private static final Comparator<BolsaTeste> POR_VALIDADE = Comparator.comparingInt(BolsaTeste::validadeDias);

    private ListaEstoque<BolsaTeste> lista;

    @BeforeEach
    void setUp() {
        lista = new ListaEstoque<>();
    }

    private static BolsaTeste bolsa(long id, int validadeDias) {
        return new BolsaTeste(id, "HEMACIAS", validadeDias, 450.0);
    }

    private void inserirValidades(int... validades) {
        for (int i = 0; i < validades.length; i++) {
            lista.inserirOrdenado(bolsa(i + 1, validades[i]), POR_VALIDADE);
        }
    }

    /**
     * Retorna os ids na ordem da lista. Como a classe não expõe os nós,
     * remove sempre o primeiro (critério que aceita qualquer elemento).
     * Esvazia a lista.
     */
    private List<Long> esvaziarRegistrandoOrdem() {
        List<Long> ordem = new ArrayList<>();
        Optional<BolsaTeste> removida;
        while ((removida = lista.remover(b -> true)).isPresent()) {
            ordem.add(removida.get().id());
        }
        return ordem;
    }

    @Nested
    @DisplayName("Lista recém-criada")
    class ListaNova {

        @Test
        void listaNovaFicaVazia() {
            assertTrue(lista.estaVazia());
            assertEquals(0, lista.tamanho());
        }
    }

    @Nested
    @DisplayName("inserirOrdenado (FEFO)")
    class InserirOrdenado {

        @Test
        void inserirEmListaVazia() {
            lista.inserirOrdenado(bolsa(1, 10), POR_VALIDADE);

            assertEquals(1, lista.tamanho());
            assertFalse(lista.estaVazia());
            assertEquals(List.of(1L), esvaziarRegistrandoOrdem());
        }

        @Test
        void menorValidadeViraInicio() {
            inserirValidades(20, 30, 5);

            assertEquals(List.of(3L, 1L, 2L), esvaziarRegistrandoOrdem());
        }

        @Test
        void inserirNoMeio() {
            inserirValidades(10, 30, 20);

            assertEquals(List.of(1L, 3L, 2L), esvaziarRegistrandoOrdem());
        }

        @Test
        void inserirNoFim() {
            inserirValidades(10, 20, 30);

            assertEquals(List.of(1L, 2L, 3L), esvaziarRegistrandoOrdem());
        }

        @Test
        void validadesIguaisMantemOrdemDeChegada() {
            inserirValidades(15, 15, 10, 15);

            assertEquals(List.of(3L, 1L, 2L, 4L), esvaziarRegistrandoOrdem());
        }

        @Test
        void insercoesForaDeOrdemResultamOrdenadas() {
            inserirValidades(42, 7, 19, 3, 88, 25, 1, 60, 14, 33);

            assertEquals(List.of(7L, 4L, 2L, 9L, 3L, 6L, 10L, 1L, 8L, 5L), esvaziarRegistrandoOrdem());
        }

        @Test
        void inserirNuloLancaExcecao() {
            // Em C a bolsa é passada por valor e não pode ser NULL;
            // em Java a lista rejeita null explicitamente.
            assertThrows(NullPointerException.class, () -> lista.inserirOrdenado(null, POR_VALIDADE));
            assertEquals(0, lista.tamanho());
        }

        @Test
        void inserirComCriterioNuloLancaExcecao() {
            assertThrows(NullPointerException.class, () -> lista.inserirOrdenado(bolsa(1, 10), null));
            assertEquals(0, lista.tamanho());
        }
    }

    @Nested
    @DisplayName("removerPrimeiro")
    class RemoverPrimeiro {

        @Test
        void removerPrimeiroDevolveOQueVenceAntes() {
            inserirValidades(20, 5, 12);

            BolsaTeste retirada = lista.removerPrimeiro().orElseThrow();

            assertEquals(2, retirada.id());
            assertEquals(5, retirada.validadeDias());
            assertEquals(List.of(3L, 1L), esvaziarRegistrandoOrdem());
        }

        @Test
        void removerPrimeiroAteEsvaziar() {
            inserirValidades(9, 3, 6);

            List<Integer> ordem = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                ordem.add(lista.removerPrimeiro().map(BolsaTeste::validadeDias).orElse(-1));
            }

            assertEquals(List.of(3, 6, 9), ordem);
            assertTrue(lista.estaVazia());
            assertEquals(0, lista.tamanho());
        }

        @Test
        void removerPrimeiroEmListaVaziaRetornaVazio() {
            assertTrue(lista.removerPrimeiro().isEmpty());
            assertEquals(0, lista.tamanho());
        }
    }

    @Nested
    @DisplayName("buscar")
    class Buscar {

        @Test
        void buscarExistenteRetornaElemento() {
            inserirValidades(10, 20, 30);

            Optional<BolsaTeste> encontrada = lista.buscar(b -> b.id() == 2);

            assertTrue(encontrada.isPresent());
            assertEquals(2, encontrada.get().id());
            assertEquals(20, encontrada.get().validadeDias());
        }

        @Test
        void buscarInexistenteRetornaVazio() {
            inserirValidades(10, 20);

            assertTrue(lista.buscar(b -> b.id() == 99).isEmpty());
        }

        @Test
        void buscarEmListaVaziaRetornaVazio() {
            assertTrue(lista.buscar(b -> b.id() == 1).isEmpty());
        }

        @Test
        void buscarComCriterioNuloLancaExcecao() {
            assertThrows(NullPointerException.class, () -> lista.buscar(null));
        }

        @Test
        void buscarPorOutroCampoUsandoPredicate() {
            lista.inserirOrdenado(new BolsaTeste(1, "HEMACIAS", 10, 450.0), POR_VALIDADE);
            lista.inserirOrdenado(new BolsaTeste(2, "PLAQUETAS", 20, 300.0), POR_VALIDADE);

            Optional<BolsaTeste> encontrada = lista.buscar(b -> b.tipoComponente().equals("PLAQUETAS"));

            assertEquals(2, encontrada.orElseThrow().id());
        }

        @Test
        void buscarNaoAlteraALista() {
            inserirValidades(10, 20, 30);

            lista.buscar(b -> b.id() == 2);

            assertEquals(3, lista.tamanho());
        }

        @Test
        void buscarDevolveAMesmaReferenciaDoEstoque() {
            // Diferença em relação ao C: lá, buscarBolsaPorId devolve uma
            // CÓPIA. Aqui, a lista guarda a referência, então alterar o
            // objeto encontrado altera a bolsa que está no estoque.
            BolsaTeste original = bolsa(1, 10);
            lista.inserirOrdenado(original, POR_VALIDADE);

            BolsaTeste encontrada = lista.buscar(b -> b.id() == 1).orElseThrow();
            encontrada.setVolumeMl(0.0);

            assertSame(original, encontrada);
            assertEquals(0.0, lista.buscar(b -> b.id() == 1).orElseThrow().volumeMl());
        }
    }

    @Nested
    @DisplayName("remover")
    class Remover {

        @Test
        void removerDoInicio() {
            inserirValidades(10, 20, 30);

            assertEquals(1, lista.remover(b -> b.id() == 1).orElseThrow().id());
            assertEquals(List.of(2L, 3L), esvaziarRegistrandoOrdem());
        }

        @Test
        void removerDoMeio() {
            inserirValidades(10, 20, 30);

            assertTrue(lista.remover(b -> b.id() == 2).isPresent());
            assertEquals(List.of(1L, 3L), esvaziarRegistrandoOrdem());
        }

        @Test
        void removerDoFim() {
            inserirValidades(10, 20, 30);

            assertTrue(lista.remover(b -> b.id() == 3).isPresent());
            assertEquals(List.of(1L, 2L), esvaziarRegistrandoOrdem());
        }

        @Test
        void removerUnicoDeixaListaVazia() {
            inserirValidades(10);

            assertTrue(lista.remover(b -> b.id() == 1).isPresent());
            assertTrue(lista.estaVazia());
            assertEquals(0, lista.tamanho());
        }

        @Test
        void removerInexistenteNaoAlteraLista() {
            inserirValidades(10, 20);

            assertTrue(lista.remover(b -> b.id() == 99).isEmpty());
            assertEquals(2, lista.tamanho());
            assertEquals(List.of(1L, 2L), esvaziarRegistrandoOrdem());
        }

        @Test
        void removerEmListaVaziaRetornaVazio() {
            assertTrue(lista.remover(b -> b.id() == 1).isEmpty());
        }

        @Test
        void removerComCriterioNuloLancaExcecao() {
            assertThrows(NullPointerException.class, () -> lista.remover(null));
        }

        @Test
        void removerRemoveApenasOPrimeiroQueAtendeAoCriterio() {
            lista.inserirOrdenado(new BolsaTeste(1, "PLASMA", 10, 200.0), POR_VALIDADE);
            lista.inserirOrdenado(new BolsaTeste(2, "PLASMA", 20, 200.0), POR_VALIDADE);

            assertEquals(1, lista.remover(b -> b.tipoComponente().equals("PLASMA")).orElseThrow().id());
            assertEquals(1, lista.tamanho());
        }

        @Test
        void removerTodasUmaAUma() {
            inserirValidades(10, 20, 30, 40, 50);

            for (long id = 1; id <= 5; id++) {
                final long alvo = id;
                assertTrue(lista.remover(b -> b.id() == alvo).isPresent());
            }
            assertTrue(lista.estaVazia());
        }

        @Test
        void removerMantemOrdemFefo() {
            inserirValidades(40, 10, 30, 20, 50);

            lista.remover(b -> b.id() == 3);
            lista.inserirOrdenado(bolsa(6, 25), POR_VALIDADE);

            assertEquals(List.of(2L, 4L, 6L, 1L, 5L), esvaziarRegistrandoOrdem());
        }
    }

    @Nested
    @DisplayName("listar")
    class Listar {

        @Test
        void listarDevolveEmOrdemFefo() {
            inserirValidades(30, 10, 20);

            List<Long> ids = lista.listar().stream().map(BolsaTeste::id).toList();

            assertEquals(List.of(2L, 3L, 1L), ids);
            assertEquals(3, lista.tamanho());
        }

        @Test
        void listarDevolveCopiaQueNaoAlteraALista() {
            inserirValidades(10, 20);

            List<BolsaTeste> copia = lista.listar();

            assertThrows(UnsupportedOperationException.class, () -> copia.add(bolsa(9, 5)));
            assertEquals(2, lista.tamanho());
        }

        @Test
        void listarListaVaziaDevolveListaVazia() {
            assertTrue(lista.listar().isEmpty());
        }
    }

    @Nested
    @DisplayName("limpar")
    class Limpar {

        @Test
        void limparEsvaziaEPermiteReuso() {
            inserirValidades(10, 20, 30);

            lista.limpar();
            assertTrue(lista.estaVazia());
            assertTrue(lista.buscar(b -> true).isEmpty());

            lista.inserirOrdenado(bolsa(10, 5), POR_VALIDADE);
            assertEquals(1, lista.tamanho());
        }

        @Test
        void limparListaVaziaNaoFalha() {
            lista.limpar();
            assertEquals(0, lista.tamanho());
        }
    }

    @Test
    void listaComMuitasBolsasFicaOrdenada() {
        for (long id = 1; id <= 1000; id++) {
            lista.inserirOrdenado(bolsa(id, (int) ((id * 37) % 97) + 1), POR_VALIDADE);
        }

        assertEquals(1000, lista.tamanho());

        int anterior = Integer.MIN_VALUE;
        boolean ordenada = true;
        Optional<BolsaTeste> retirada;
        int retiradas = 0;
        while (retiradas <= 1000 && (retirada = lista.removerPrimeiro()).isPresent()) {
            retiradas++;
            if (retirada.get().validadeDias() < anterior) {
                ordenada = false;
            }
            anterior = retirada.get().validadeDias();
        }

        assertEquals(1000, retiradas);
        assertTrue(ordenada);
        assertEquals(97, anterior);
        assertTrue(lista.estaVazia());
    }
}
