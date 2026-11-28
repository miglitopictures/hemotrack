package com.hemotrack.backend.config;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.CredenciaisInvalidasException;
import com.hemotrack.backend.compartilhado.excecoes.DadosInvalidosException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoProcessavelException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

@Order (Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String BASE_TIPO = "https://hemotrack.dev/erros/";

    public record ErroDeCampo(String campo, String mensagem) { }

    
    @ExceptionHandler (ConflitoException.class)
    public ProblemDetail tratarConflito(ConflitoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problema.setType(URI.create(BASE_TIPO + ex.getCodigo()));
        problema.setTitle(ex.getTitulo());
        return problema;
    }

    @ExceptionHandler (MethodArgumentNotValidException.class)
    public ProblemDetail tratarCamposInvalidos(MethodArgumentNotValidException ex) {
        List<ErroDeCampo> erros = new ArrayList<>();

        for (FieldError erro : ex.getBindingResult().getFieldErrors()) {
            erros.add(new ErroDeCampo(erro.getField(), erro.getDefaultMessage()));
        }

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Um ou mais campos estão inválidos.");
        problema.setType(URI.create(BASE_TIPO + "validacao"));
        problema.setTitle("Dados inválidos");
        problema.setProperty("errors", erros);
        return problema;
    
    }

    // regra de negocio violada em um campo (lancada pelo service): mesmo formato do 400 de validacao,
    // para o front mostrar a mensagem embaixo do input certo.
    @ExceptionHandler (DadosInvalidosException.class)
    public ProblemDetail tratarDadosInvalidos(DadosInvalidosException ex) {
        List<ErroDeCampo> erros = new ArrayList<>();
        erros.add(new ErroDeCampo(ex.getCampo(), ex.getMessage()));

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Um ou mais campos estão inválidos.");
        problema.setType(URI.create(BASE_TIPO + "validacao"));
        problema.setTitle("Dados inválidos");
        problema.setProperty("errors", erros);
        return problema;
    }

    @ExceptionHandler (DataIntegrityViolationException.class)
    public ProblemDetail tratarViolacaoDeIntegridade(DataIntegrityViolationException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "O registro conflita com um já existente (CNPJ ou email duplicado).");
        problema.setType(URI.create(BASE_TIPO + "conflito-de-dados"));
        problema.setTitle("Conflito de dados");
        return problema;    
    }

    @ExceptionHandler  (CredenciaisInvalidasException.class)
    public ProblemDetail tratarCredenciaisInvalidas(CredenciaisInvalidasException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        problema.setType(URI.create(BASE_TIPO + "credenciais-invalidas"));
        problema.setTitle(("Credenciais inválidas"));
        return problema;
    }

    @ExceptionHandler (NaoEncontradoException.class)
    public  ProblemDetail tratarNaoEncontrado(NaoEncontradoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problema.setType(URI.create(BASE_TIPO + ex.getCodigo()));
        problema.setTitle(ex.getTitulo());        
        return problema;
    }

    @ExceptionHandler (RegraVioladaException.class)
    public ProblemDetail tratarRegraViolada(RegraVioladaException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problema.setType(URI.create(BASE_TIPO + ex.getCodigo()));
        problema.setTitle(ex.getTitulo());
        return problema;
    }

    @ExceptionHandler (NaoProcessavelException.class)
    public ProblemDetail tratarNaoProcessavel(NaoProcessavelException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422), ex.getMessage());
        problema.setType(URI.create(BASE_TIPO + ex.getCodigo()));
        problema.setTitle(ex.getTitulo());
        return problema;
    }

}