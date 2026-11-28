package com.hemotrack.backend.requisicao.negocio.dominio;

import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

/**
 * Objeto de valor: motivo da recusa de uma requisicao pelo hemocentro.
 * Imutavel (record) e nunca vazio (invariante I3), validado no construtor.
 * Espacos nas pontas sao removidos.
 */
public record MotivoRecusa(String texto) {

    public MotivoRecusa {
        if (texto == null || texto.isBlank()) {
            throw RegraVioladaException.motivoRecusaObrigatorio();
        }
        texto = texto.strip();
    }
}