package com.hemotrack.backend.acesso.apresentacao;

import java.time.Instant;

public record LoginResponse(String token, Instant expiraEm) { }
