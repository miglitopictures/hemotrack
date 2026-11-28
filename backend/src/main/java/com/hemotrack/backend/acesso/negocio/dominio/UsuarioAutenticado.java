package com.hemotrack.backend.acesso.negocio.dominio;

// quem esta fazendo a requisicao (JWT).
public record UsuarioAutenticado(Long usuarioId, Long instituicaoId, Papel papel) { }
