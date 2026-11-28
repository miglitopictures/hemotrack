package com.hemotrack.backend.compartilhado.excecoes;

public class NaoEncontradoException extends RuntimeException{
    private final String codigo;    
    private final String titulo;
    
    public NaoEncontradoException(String codigo, String titulo, String detalhe){
        super(detalhe);
        this.codigo = codigo;
        this.titulo = titulo;
    }

    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }

    public static NaoEncontradoException instituicao(Long id) {
        return new NaoEncontradoException("instituicao-nao-encontrada", "Instituição não encontrada", "Não existe instituição com o id " + id + ".");
    }

    public static NaoEncontradoException usuario(Long id) {
        return new NaoEncontradoException("usuario-nao-encontrado", "Usuário não encontrado", "Não existe usuário com o id " + id + " nessa instituição.");
    }

    public static NaoEncontradoException requisicao() {
        return new NaoEncontradoException("requisicao-nao-encontrada", "Requisição não encontrada",
                                          "Requisição não encontrada");
    }

    public static NaoEncontradoException hemocomponente() {
        return new NaoEncontradoException("hemocomponente-nao-encontrado", "Hemocomponente não encontrado",
                                          "Hemocomponente não encontrado");
    }
}
