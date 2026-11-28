package com.hemotrack.backend.relatorio;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;

/** Unidade (hemocomponente) disponível em estoque. */
public record UnidadeEstoque(long id, TipoHemocomponente tipo, TipoABO abo, FatorRh rh, int volumeMl) {
}
