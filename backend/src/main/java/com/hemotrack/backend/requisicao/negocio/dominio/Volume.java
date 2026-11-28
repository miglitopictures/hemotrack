package com.hemotrack.backend.requisicao.negocio.dominio;

import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

/**
 * Objeto de valor: volume em mililitros de um pedido ou de uma bolsa.
 * Imutavel (record) e sempre maior que zero (invariante I1), validado no construtor.
 */
public record Volume(double mililitros) {

    public Volume {
        // NaN tambem e recusado: comparacoes com NaN sao sempre falsas
        if (Double.isNaN(mililitros) || mililitros <= 0) {
            throw RegraVioladaException.volumeInvalido();
        }
    }

    public Volume somar(Volume outro) {
        return new Volume(mililitros + outro.mililitros);
    }

    // I7: a soma dos volumes alocados cobre o volume pedido
    public boolean cobre(Volume pedido) {
        return mililitros >= pedido.mililitros;
    }
}