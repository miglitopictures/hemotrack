package com.hemotrack.backend.acesso.apresentacao;

public record CadastroResponse(
        InstituicaoResponse instituicao,
        UsuarioResponse administrador
) { }