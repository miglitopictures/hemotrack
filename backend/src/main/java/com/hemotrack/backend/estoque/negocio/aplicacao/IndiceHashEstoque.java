package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

public class IndiceHashEstoque<T> {

    private static final double FATOR_DE_CARGA_MAXIMO = 0.75;

    private static class NoHash<T> {
        private final long chave;
        private final T elemento;
        private NoHash<T> proximo;

        private NoHash(long chave, T elemento, NoHash<T> proximo) {
            this.chave = chave;
            this.elemento = elemento;
            this.proximo = proximo;
        }
    }

    private NoHash<T>[] baldes;
    private int quantidade;

    public IndiceHashEstoque(int capacidadeInicial) {
        if (capacidadeInicial <= 0) {
            throw new IllegalArgumentException("A capacidade deve ser maior que zero");
        }

        this.baldes = novosBaldes(capacidadeInicial);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> NoHash<T>[] novosBaldes(int capacidade) {
        return (NoHash<T>[]) new NoHash[capacidade];
    }

    /**
     * Função de hash: mistura os bits do id (multiplicação por uma constante ímpar grande e
     * deslocamentos, como no finalizador do MurmurHash3) e reduz o resultado ao intervalo
     * [0, capacidade) com o resto da divisão sem sinal. É a mesma conta da versão em C, então
     * a mesma chave cai no mesmo balde nas duas linguagens.
     */
    private static int calcularIndice(long chave, int capacidade) {
        long x = chave;
        x ^= x >>> 33;
        x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33;
        return (int) Long.remainderUnsigned(x, capacidade);
    }

    /** Complexidade: O(1). Só aplica a função de hash, sem percorrer nada. */
    public int indice(long chave) {
        return calcularIndice(chave, baldes.length);
    }

    /**
     * Complexidade: O(1) amortizado e O(n) no pior caso. A verificação de duplicata e o
     * encadeamento no início do balde custam O(1) em média. Quando o fator de carga passa de
     * 0,75 o vetor de baldes dobra e reposiciona tudo em O(n); como isso só acontece depois de
     * a quantidade dobrar, o custo dividido entre as inserções continua O(1).
     */
    public boolean inserir(long chave, T elemento) {
        Objects.requireNonNull(elemento, "O elemento não pode ser nulo");

        if (buscar(chave).isPresent()) {
            return false;
        }

        int posicao = indice(chave);
        baldes[posicao] = new NoHash<>(chave, elemento, baldes[posicao]);
        quantidade++;

        if ((double) quantidade / baldes.length > FATOR_DE_CARGA_MAXIMO) {
            redimensionar();
        }

        return true;
    }

    /**
     * Complexidade: O(1) em média e O(n) no pior caso. Vai direto ao balde da chave e percorre
     * só a lista de colisões daquele balde; o pior caso é todas as chaves caírem no mesmo balde.
     */
    public Optional<T> buscar(long chave) {
        NoHash<T> atual = baldes[indice(chave)];

        while (atual != null) {
            if (atual.chave == chave) {
                return Optional.of(atual.elemento);
            }

            atual = atual.proximo;
        }

        return Optional.empty();
    }

    /** Complexidade: O(1) em média e O(n) no pior caso, pelo mesmo motivo da busca. */
    public boolean remover(long chave) {
        int posicao = indice(chave);
        NoHash<T> anterior = null;
        NoHash<T> atual = baldes[posicao];

        while (atual != null) {
            if (atual.chave == chave) {
                if (anterior == null) {
                    baldes[posicao] = atual.proximo;
                } else {
                    anterior.proximo = atual.proximo;
                }

                quantidade--;
                return true;
            }

            anterior = atual;
            atual = atual.proximo;
        }

        return false;
    }

    /** Complexidade: O(n). Cria o dobro de baldes e reposiciona cada item uma vez, reaproveitando os nós. */
    private void redimensionar() {
        NoHash<T>[] antigos = baldes;
        baldes = novosBaldes(antigos.length * 2);

        for (NoHash<T> balde : antigos) {
            NoHash<T> atual = balde;

            while (atual != null) {
                NoHash<T> proximo = atual.proximo;
                int destino = indice(atual.chave);
                atual.proximo = baldes[destino];
                baldes[destino] = atual;
                atual = proximo;
            }
        }
    }

    public int tamanho() {
        return quantidade;
    }

    public int capacidade() {
        return baldes.length;
    }

    /** Complexidade: O(capacidade). Desliga todos os baldes; o Garbage Collector recolhe os nós. */
    public void limpar() {
        Arrays.fill(baldes, null);
        quantidade = 0;
    }
}