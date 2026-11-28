package com.hemotrack.backend.acesso.apresentacao;

import jakarta.validation.constraints.NotNull;

public record AlterarMembroRequest(
    @NotNull (message = "Informe se o membro fica ativo ou inativo")
    Boolean ativo
) { }
