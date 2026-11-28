package com.hemotrack.backend.relatorio;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;

/** Requisição de hemocomponente (versão leve, só para processamento em memória). */
public record RegistroRequisicao(long id, long hospitalId, TipoHemocomponente tipo, TipoABO abo,
                                 FatorRh rh, int volumeMl, Prioridade prioridade) {
}
