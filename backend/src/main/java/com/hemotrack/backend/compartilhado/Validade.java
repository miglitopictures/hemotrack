package com.hemotrack.backend.compartilhado;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Objeto de valor: data de validade de uma bolsa. Imutavel (record), validado no construtor.
 * Compartilhado por Estoque (a bolsa) e Requisicao (a bolsa reservada).
 *
 * Regras:
 * - "Vencida" e calculada, nunca gravada: a bolsa vence no proprio dia da validade.
 * - FEFO (First Expired, First Out): a ordem natural poe a validade mais proxima primeiro.
 */
public record Validade(LocalDate data) implements Comparable<Validade> {

    public Validade {
        Objects.requireNonNull(data, "Data de validade é obrigatória");
    }

    public boolean venceuEm(LocalDate hoje) {
        return !hoje.isBefore(data);
    }

    // FEFO: a que vence antes vem primeiro
    @Override
    public int compareTo(Validade outra) {
        return data.compareTo(outra.data);
    }
}