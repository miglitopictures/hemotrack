package com.hemotrack.backend.requisicao.apresentacao;

import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;

import jakarta.validation.constraints.NotNull;

// Corpo do PUT /requisicoes/{id}: so a prioridade muda (I4).
public record AlterarPrioridadeRequest(@NotNull Prioridade prioridade) {
}