package com.hemotrack.backend.requisicao.apresentacao;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.requisicao.negocio.dominio.PedidoDeHemocomponente;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.TipoSanguineo;
import com.hemotrack.backend.requisicao.negocio.dominio.Volume;

import jakarta.validation.constraints.NotNull;

// Corpo do POST /requisicoes: mesmos campos do JSON de antes (o front nao muda).
// So os campos do pedido entram; status, hemocentro e datas sao da raiz, nao do cliente.
public record CriarRequisicaoRequest(
    @NotNull Long hospitalId,
    @NotNull TipoHemocomponente tipo,
    @NotNull TipoABO abo,
    @NotNull FatorRh rh,
    double volumeMl,
    @NotNull Prioridade prioridade,
    String observacoes) {

    // volume zero ou negativo para aqui, no objeto de valor Volume (I1), com o mesmo 400 de antes
    public Requisicao paraRequisicao() {
        PedidoDeHemocomponente pedido = new PedidoDeHemocomponente(
            tipo, new TipoSanguineo(abo, rh), new Volume(volumeMl));
        return new Requisicao(hospitalId, pedido, prioridade, observacoes);
    }
}