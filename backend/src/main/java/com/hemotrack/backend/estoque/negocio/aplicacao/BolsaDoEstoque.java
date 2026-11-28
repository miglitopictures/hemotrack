package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;

/**
 * A bolsa do Estoque como os outros contextos a enxergam (Requisicao, Expedicao, Indicadores).
 * E uma copia so de leitura: quem muda a bolsa e o proprio Estoque (BolsasDoEstoque).
 *
 * Mesmos campos e nomes do JSON que a entidade gerava em /compativeis e /bolsas,
 * entao o front nao muda.
 */
public record BolsaDoEstoque(
    Long id,
    String codigoBolsa,
    Long bolsaOrigemId,
    Long instituicaoAtualId,
    Long requisicaoAlocadaId,
    TipoHemocomponente tipo,
    TipoABO abo,
    FatorRh rh,
    double volumeMl,
    LocalDate dataColeta,
    LocalDate dataValidade,
    Instant dataProcessamento,
    StatusHemocomponente status,
    boolean emTransito) {

    public static BolsaDoEstoque de(Hemocomponente h) {
        return new BolsaDoEstoque(h.getId(), h.getCodigoBolsa(), h.getBolsaOrigemId(),
            h.getInstituicaoAtualId(), h.getRequisicaoAlocadaId(), h.getTipo(), h.getAbo(), h.getRh(),
            h.getVolumeMl(), h.getDataColeta(), h.getDataValidade(), h.getDataProcessamento(),
            h.getStatus(), h.isEmTransito());
    }

    public static List<BolsaDoEstoque> de(List<Hemocomponente> bolsas) {
        List<BolsaDoEstoque> resposta = new ArrayList<>();
        for (Hemocomponente h : bolsas) {
            resposta.add(de(h));
        }
        return resposta;
    }
}
