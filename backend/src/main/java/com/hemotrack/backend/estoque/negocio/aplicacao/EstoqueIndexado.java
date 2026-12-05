package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToLongFunction;

public class EstoqueIndexado<T> {

    private final ListaEstoque<T> lista = new ListaEstoque<>();
    private final IndiceHashEstoque<T> indice;
    private final ToLongFunction<? super T> id;
    private final Comparator<? super T> ordem;

    public EstoqueIndexado(int capacidadeInicial, ToLongFunction<? super T> id, Comparator<? super T> ordem) {
        this.id = Objects.requireNonNull(id, "A função de id não pode ser nula");
        this.ordem = Objects.requireNonNull(ordem, "O critério de ordem não pode ser nulo");
        this.indice = new IndiceHashEstoque<>(capacidadeInicial);
    }

    /**
     * Complexidade: O(n). A checagem de id duplicado pelo índice é O(1) em média, mas a
     * inserção ordenada na lista percorre até a posição do elemento.
     */
    public boolean inserir(T elemento) {
        Objects.requireNonNull(elemento, "O elemento não pode ser nulo");

        long chave = id.applyAsLong(elemento);

        if (indice.buscar(chave).isPresent()) {
            return false;
        }

        lista.inserirOrdenado(elemento, ordem);
        indice.inserir(chave, elemento);

        return true;
    }

    /** Complexidade: O(1) em média. Usa só o índice, sem percorrer a lista. */
    public Optional<T> buscarPorId(long chave) {
        return indice.buscar(chave);
    }

    /**
     * Complexidade: O(n). Descobrir se o elemento existe é O(1) em média pelo índice, mas a
     * lista é simplesmente encadeada: para desligar o nó é preciso percorrê-la até ele.
     */
    public Optional<T> remover(long chave) {
        Optional<T> encontrado = indice.buscar(chave);

        if (encontrado.isEmpty()) {
            return Optional.empty();
        }

        T alvo = encontrado.get();
        indice.remover(chave);
        lista.remover(elemento -> elemento == alvo);

        return encontrado;
    }

    public List<T> listar() {
        return lista.listar();
    }

    public int tamanho() {
        return lista.tamanho();
    }

    public boolean estaVazio() {
        return lista.estaVazia();
    }

    public void limpar() {
        lista.limpar();
        indice.limpar();
    }
}