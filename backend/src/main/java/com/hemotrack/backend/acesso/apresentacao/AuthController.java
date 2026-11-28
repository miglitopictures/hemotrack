package com.hemotrack.backend.acesso.apresentacao;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hemotrack.backend.acesso.negocio.aplicacao.AuthService;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;


@RestController 
@RequestMapping ("/auth")
public class AuthController {
    


    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest requisicao) {
        return this.authService.autenticar(requisicao);
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return authService.dadosDoUsuarioLogado(autenticado);
    }

}
