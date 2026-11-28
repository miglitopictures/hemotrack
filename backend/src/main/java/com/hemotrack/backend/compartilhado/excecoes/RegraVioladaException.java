package com.hemotrack.backend.compartilhado.excecoes;

/**
 * Regra de negocio violada pelos dados de uma operacao (ex.: volume zero, recusa sem motivo).
 * O negocio so diz qual regra foi violada; o GlobalExceptionHandler traduz para 400.
 */
public class RegraVioladaException extends RuntimeException {
    private final String codigo;
    private final String titulo;

    public RegraVioladaException(String codigo, String titulo, String detalhe) {
        super(detalhe);
        this.codigo = codigo;
        this.titulo = titulo;
    }

    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }

    // I1: o volume pedido e maior que zero
    public static RegraVioladaException volumeInvalido() {
        return new RegraVioladaException("volume-invalido", "Volume inválido",
                                         "Volume da requisição deve ser maior que zero");
    }

    // I3: recusa sempre tem motivo
    public static RegraVioladaException motivoRecusaObrigatorio() {
        return new RegraVioladaException("motivo-recusa-obrigatorio", "Motivo da recusa obrigatório",
                                         "Motivo da recusa é obrigatório");
    }

    // I7: a soma dos volumes alocados cobre o volume pedido
    public static RegraVioladaException volumeInsuficiente(double selecionado, double pedido) {
        return new RegraVioladaException("volume-insuficiente", "Volume insuficiente",
            "Volume selecionado (" + selecionado + " ml) não atende ao solicitado (" + pedido + " ml)");
    }
}