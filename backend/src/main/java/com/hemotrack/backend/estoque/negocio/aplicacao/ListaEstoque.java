package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Lista encadeada simples para manter bolsas em memória.
 *
 * Pode ser usada, por exemplo, como ListaEstoque<Bolsa>.
 */
public class ListaEstoque<T> {

    /* Referência para o primeiro nó da lista. */
    private No<T> inicio;

    /* Quantidade atual de elementos. */
    private int quantidade;

    /**
     * Nó que guarda um elemento e uma referência ao próximo nó.
     */
    private static class No<T> {
        private final T elemento;
        private No<T> proximo;

        private No(T elemento) {
            this.elemento = elemento;
        }
    }

    /**
     * Complexidade: O(n), com n = quantidade de elementos. O laço avança com
     * anterior/atual até o primeiro elemento que o critério coloca depois do novo;
     * no pior caso (elemento que vence por último) percorre a lista inteira, no
     * melhor caso (lista vazia ou elemento que vence antes de todos) para no
     * primeiro nó. O encadeamento em si é O(1).
     */
    public void inserirOrdenado(T elemento, Comparator<? super T> criterio) {
        Objects.requireNonNull(elemento, "O elemento não pode ser nulo");
        Objects.requireNonNull(criterio, "O critério não pode ser nulo");

        No<T> novoNo = new No<>(elemento);
        No<T> anterior = null;
        No<T> atual = inicio;

        while (atual != null && criterio.compare(atual.elemento, elemento) <= 0) {
            anterior = atual;
            atual = atual.proximo;
        }

        novoNo.proximo = atual;

        if (anterior == null) {
            inicio = novoNo;
        } else {
            anterior.proximo = novoNo;
        }

        quantidade++;
    }

    /**
     * Complexidade: O(1). Como a lista está em ordem FEFO, o elemento que vence
     * primeiro é sempre o início; o método só avança a referência inicio, sem
     * percorrer a lista.
     */
    public Optional<T> removerPrimeiro() {
        if (inicio == null) {
            return Optional.empty();
        }

        T removido = inicio.elemento;
        inicio = inicio.proximo;
        quantidade--;

        return Optional.of(removido);
    }

    /**
     * Percorre a lista e devolve o primeiro elemento que atende
     * ao critério informado.
     *
     * Exemplo de uso:
     * estoque.buscar(bolsa -> bolsa.getId().equals(idProcurado));
     *
     * @param criterio condição usada para encontrar o elemento
     * @return elemento encontrado, ou Optional vazio
     */
    public Optional<T> buscar(Predicate<? super T> criterio) {
        Objects.requireNonNull(criterio, "O critério não pode ser nulo");

        No<T> atual = inicio;

        while (atual != null) {
            if (criterio.test(atual.elemento)) {
                return Optional.of(atual.elemento);
            }

            atual = atual.proximo;
        }

        return Optional.empty();
    }

    /**
     * Remove o primeiro elemento que atende ao critério informado.
     *
     * @param criterio condição usada para escolher o elemento
     * @return elemento removido, ou Optional vazio se não foi encontrado
     */
    public Optional<T> remover(Predicate<? super T> criterio) {
        Objects.requireNonNull(criterio, "O critério não pode ser nulo");

        No<T> anterior = null;
        No<T> atual = inicio;

        while (atual != null) {
            if (criterio.test(atual.elemento)) {
                if (anterior == null) {
                    // O nó removido era o primeiro da lista.
                    inicio = atual.proximo;
                } else {
                    // O nó anterior passa a apontar para o próximo.
                    anterior.proximo = atual.proximo;
                }

                quantidade--;
                return Optional.of(atual.elemento);
            }

            anterior = atual;
            atual = atual.proximo;
        }

        return Optional.empty();
    }

    /**
     * Complexidade: O(n). Percorre a lista uma vez, do início ao fim, copiando os elementos
     * na ordem em que estão; a cópia é imutável para que ninguém altere a lista por fora.
     */
    public List<T> listar() {
        List<T> elementos = new ArrayList<>(quantidade);
        No<T> atual = inicio;

        while (atual != null) {
            elementos.add(atual.elemento);
            atual = atual.proximo;
        }

        return List.copyOf(elementos);
    }

    /** Retorna quantos elementos estão armazenados. */
    public int tamanho() {
        return quantidade;
    }

    /** Informa se a lista está vazia. */
    public boolean estaVazia() {
        return quantidade == 0;
    }

    /**
     * Desconecta todos os nós da lista.
     * A memória será recuperada pelo Garbage Collector do Java.
     */
    public void limpar() {
        inicio = null;
        quantidade = 0;
    }
}