package com.hemotrack.backend.compartilhado.excecoes;

/**
 * Pedido valido, mas que o sistema nao consegue atender com os dados que tem
 * (ex.: municipio fora do mapa de distribuicao). O GlobalExceptionHandler traduz para 422.
 */
public class NaoProcessavelException extends RuntimeException {
    private final String codigo;
    private final String titulo;

    public NaoProcessavelException(String codigo, String titulo, String detalhe) {
        super(detalhe);
        this.codigo = codigo;
        this.titulo = titulo;
    }

    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }

    public static NaoProcessavelException semRota(String origem, String destino) {
        return new NaoProcessavelException("rota-inexistente", "Rota inexistente",
                                           "Não existe rota entre " + origem + " e " + destino);
    }

    public static NaoProcessavelException municipioForaDoMapa(String municipio, String razaoSocial) {
        return new NaoProcessavelException("municipio-fora-do-mapa", "Município fora do mapa",
            "Município fora do mapa de distribuição: " + municipio + " (" + razaoSocial + ")");
    }

    // #65: o hemocentro nao tem bolsas compativeis que somem o volume pedido
    public static NaoProcessavelException estoqueInsuficiente(double disponivelMl, double pedidoMl) {
        return new NaoProcessavelException("estoque-insuficiente", "Estoque insuficiente",
            "Estoque compatível insuficiente: " + disponivelMl + " ml disponíveis para "
            + pedidoMl + " ml pedidos");
    }
}