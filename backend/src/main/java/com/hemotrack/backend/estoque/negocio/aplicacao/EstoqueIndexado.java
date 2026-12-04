package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToLongFunction;

public class EstoqueIndexado<T> {

    public EstoqueIndexado(int capacidadeInicial, ToLongFunction<? super T> id, Comparator<? super T> ordem) {
    }

    public boolean inserir(T elemento) {
        return false;
    }

    public Optional<T> buscarPorId(long id) {
        return Optional.empty();
    }

    public Optional<T> remover(long id) {
        return Optional.empty();
    }

    public List<T> listar() {
        return List.of();
    }

    public int tamanho() {
        return 0;
    }

    public boolean estaVazio() {
        return true;
    }

    public void limpar() {
    }
}
