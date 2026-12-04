package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.Objects;
import java.util.Optional;
import java.util.function.ToLongFunction;

public class HistoricoOperacoes<T> {

    public enum TipoOperacao { ENTRADA, SAIDA, ALOCACAO }

    public record Operacao<T>(TipoOperacao tipo, T elemento, Long requisicaoId) {

        public Operacao {
            Objects.requireNonNull(tipo, "O tipo da operação não pode ser nulo");
            Objects.requireNonNull(elemento, "O elemento da operação não pode ser nulo");
        }

        public static <T> Operacao<T> entrada(T elemento) {
            return new Operacao<>(TipoOperacao.ENTRADA, elemento, null);
        }

        public static <T> Operacao<T> saida(T elemento) {
            return new Operacao<>(TipoOperacao.SAIDA, elemento, null);
        }

        public static <T> Operacao<T> alocacao(T elemento, long requisicaoId) {
            return new Operacao<>(TipoOperacao.ALOCACAO, elemento, requisicaoId);
        }
    }

    private static class No<T> {
        private final Operacao<T> operacao;
        private final No<T> abaixo;

        private No(Operacao<T> operacao, No<T> abaixo) {
            this.operacao = operacao;
            this.abaixo = abaixo;
        }
    }

    private final ToLongFunction<? super T> id;
    private No<T> topo;
    private int tamanho;

    public HistoricoOperacoes(ToLongFunction<? super T> id) {
        this.id = Objects.requireNonNull(id, "A função de id não pode ser nula");
    }

    /** Complexidade: O(1). O novo nó entra no topo e aponta para o antigo topo. */
    public void registrar(Operacao<T> operacao) {
        Objects.requireNonNull(operacao, "A operação não pode ser nula");

        topo = new No<>(operacao, topo);
        tamanho++;
    }

    /** Complexidade: O(1). */
    public Optional<Operacao<T>> topo() {
        return topo == null ? Optional.empty() : Optional.of(topo.operacao);
    }

    /** Complexidade: O(1). */
    public Optional<Operacao<T>> desempilhar() {
        if (topo == null) {
            return Optional.empty();
        }

        Operacao<T> operacao = topo.operacao;
        topo = topo.abaixo;
        tamanho--;

        return Optional.of(operacao);
    }

    /**
     * Complexidade: O(n), com n elementos no estoque. Consultar o topo é O(1), mas desfazer uma
     * entrada remove o elemento do estoque e desfazer uma saída ou alocação o reinsere na posição
     * FEFO; as duas operações do estoque são O(n). A operação só sai da pilha se o estoque aceitar
     * a reversão.
     */
    public boolean desfazer(EstoqueIndexado<T> estoque) {
        Objects.requireNonNull(estoque, "O estoque não pode ser nulo");

        if (topo == null) {
            return false;
        }

        Operacao<T> operacao = topo.operacao;

        boolean revertida = switch (operacao.tipo()) {
            case ENTRADA -> estoque.remover(id.applyAsLong(operacao.elemento())).isPresent();
            case SAIDA, ALOCACAO -> estoque.inserir(operacao.elemento());
        };

        if (revertida) {
            desempilhar();
        }

        return revertida;
    }

    public int tamanho() {
        return tamanho;
    }

    public boolean estaVazio() {
        return topo == null;
    }

    public void limpar() {
        topo = null;
        tamanho = 0;
    }
}