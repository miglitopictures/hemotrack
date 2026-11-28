package com.hemotrack.backend.requisicao.negocio.dominio;

import java.time.LocalDate;
import java.util.Objects;

import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.Validade;

/**
 * Objeto de valor: a bolsa como a Requisicao a ve no momento da alocacao (glossario:
 * "Bolsa (Requisicao): candidata a atender um pedido"). Imutavel, validado no construtor.
 *
 * Guarda o hemocentro onde a bolsa esta (I5) e os dados que decidem a I6.
 * "Estar livre" e regra do agregado Bolsa, no Estoque, e nao entra aqui.
 */
public record BolsaReservada(Long bolsaId, Long hemocentroId, TipoHemocomponente tipo,
                             TipoSanguineo tipoSanguineo, Volume volume, Validade validade) {

    public BolsaReservada {
        Objects.requireNonNull(bolsaId, "Id da bolsa é obrigatório");
        Objects.requireNonNull(hemocentroId, "Hemocentro da bolsa é obrigatório");
        Objects.requireNonNull(tipo, "Tipo de hemocomponente é obrigatório");
        Objects.requireNonNull(tipoSanguineo, "Tipo sanguíneo é obrigatório");
        Objects.requireNonNull(volume, "Volume é obrigatório");
        Objects.requireNonNull(validade, "Validade é obrigatória");
    }

    // I6: do tipo pedido, compativel em ABO/Rh e nao vencida na data da alocacao
    public boolean atende(PedidoDeHemocomponente pedido, LocalDate hoje) {
        if (validade.venceuEm(hoje)) {
            return false;
        }
        return pedido.atendidoPor(tipo, tipoSanguineo);
    }
}