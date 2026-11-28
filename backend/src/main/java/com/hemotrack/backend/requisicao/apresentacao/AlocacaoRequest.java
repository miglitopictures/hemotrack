package com.hemotrack.backend.requisicao.apresentacao;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;

public record AlocacaoRequest(@NotEmpty List<Long> hemocomponenteIds) {
}