package com.hemotrack.backend.compartilhado.excecoes;

public class CredenciaisInvalidasException extends RuntimeException{

    public CredenciaisInvalidasException() {
        super("Email ou senha inválidos.");
    }
    
}
