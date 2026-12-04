package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.Optional;

public class IndiceHashEstoque<T> {

    public IndiceHashEstoque(int capacidadeInicial) {
    }

    public int indice(long chave) {
        return 0;
    }

    public boolean inserir(long chave, T elemento) {
        return false;
    }

    public Optional<T> buscar(long chave) {
        return Optional.empty();
    }

    public boolean remover(long chave) {
        return false;
    }

    public int tamanho() {
        return 0;
    }

    public int capacidade() {
        return 0;
    }

    public void limpar() {
    }
}
