package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.Optional;
import java.util.function.ToLongFunction;

public class HistoricoOperacoes<T> {

    public enum TipoOperacao { ENTRADA, SAIDA, ALOCACAO }

    public record Operacao<T>(TipoOperacao tipo, T elemento, Long requisicaoId) {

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

    public HistoricoOperacoes(ToLongFunction<? super T> id) {
    }

    public void registrar(Operacao<T> operacao) {
    }

    public Optional<Operacao<T>> topo() {
        return Optional.empty();
    }

    public Optional<Operacao<T>> desempilhar() {
        return Optional.empty();
    }

    public boolean desfazer(EstoqueIndexado<T> estoque) {
        return false;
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