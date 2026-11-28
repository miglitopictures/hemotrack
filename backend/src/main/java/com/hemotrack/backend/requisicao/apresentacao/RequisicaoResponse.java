package com.hemotrack.backend.requisicao.apresentacao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

// Saida da API de requisicoes: os mesmos campos (e nomes) que a entidade expunha antes,
// para o front (lib/adapters/requisicao.ts) nao mudar. A entidade deixa de ser o contrato da API.
public record RequisicaoResponse(
    Long id,
    Instant dataCriacao,
    Long hospitalId,
    TipoHemocomponente tipo,
    TipoABO abo,
    FatorRh rh,
    double volumeMl,
    Prioridade prioridade,
    String observacoes,
    StatusRequisicao status,
    String motivoRecusa,
    Long hemocentroId,
    Instant dataEnvio,
    Instant dataEntrega) {

    public static RequisicaoResponse de(Requisicao r) {
        return new RequisicaoResponse(
            r.getId(), r.getDataCriacao(), r.getHospitalId(),
            r.getTipo(), r.getAbo(), r.getRh(), r.getVolumeMl(),
            r.getPrioridade(), r.getObservacoes(), r.getStatus(),
            r.getMotivoRecusa(), r.getHemocentroId(), r.getDataEnvio(), r.getDataEntrega());
    }

    public static List<RequisicaoResponse> de(List<Requisicao> requisicoes) {
        List<RequisicaoResponse> respostas = new ArrayList<>();
        for (Requisicao r : requisicoes) {
            respostas.add(de(r));
        }
        return respostas;
    }
}