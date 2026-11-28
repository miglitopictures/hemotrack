package com.hemotrack.backend.acesso.apresentacao;

import com.hemotrack.backend.acesso.negocio.dominio.Papel;

public record MeResponse(
    Long id,
    String nome,
    String email,
    Papel papel,
    boolean ativo,
    Long instituicaoId,
    InstituicaoResponse instituicao
) { }
