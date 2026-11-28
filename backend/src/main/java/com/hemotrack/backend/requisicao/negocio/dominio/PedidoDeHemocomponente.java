package com.hemotrack.backend.requisicao.negocio.dominio;

import java.util.Objects;

import com.hemotrack.backend.compartilhado.TipoHemocomponente;

/**
 * Objeto de valor: o que o hospital pede numa requisicao (tipo + tipo sanguineo + volume).
 * Imutavel (record), validado no construtor.
 */
public record PedidoDeHemocomponente(TipoHemocomponente tipo, TipoSanguineo tipoSanguineo, Volume volume) {

    public PedidoDeHemocomponente {
        Objects.requireNonNull(tipo, "Tipo de hemocomponente é obrigatório");
        Objects.requireNonNull(tipoSanguineo, "Tipo sanguíneo é obrigatório");
        Objects.requireNonNull(volume, "Volume é obrigatório");
    }

    // parte da I6 que nao depende da data: mesmo tipo pedido e compativel em ABO/Rh.
    // (a validade e conferida pelo agregado na alocacao, com a data de hoje)
    public boolean atendidoPor(TipoHemocomponente tipoDaBolsa, TipoSanguineo tipoSanguineoDaBolsa) {
        if (tipoDaBolsa != tipo) {
            return false;
        }
        return tipoSanguineo.podeReceberDe(tipoSanguineoDaBolsa, tipo);
    }
}