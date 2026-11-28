package com.hemotrack.backend.requisicao.negocio.dominio;

import java.util.Objects;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;

/**
 * Objeto de valor: tipo sanguineo (ABO + Rh). Imutavel (record), validado no construtor.
 * A regra de compatibilidade continua na matriz da Compatibilidade (AED); o VO so a usa
 * na linguagem do dominio: "este receptor pode receber deste doador?".
 */
public record TipoSanguineo(TipoABO abo, FatorRh rh) {

    public TipoSanguineo {
        Objects.requireNonNull(abo, "ABO é obrigatório");
        Objects.requireNonNull(rh, "Fator Rh é obrigatório");
    }

    // this = receptor (o pedido); doador = a bolsa. Base da I6.
    public boolean podeReceberDe(TipoSanguineo doador, TipoHemocomponente tipo) {
        return Compatibilidade.podeReceber(tipo, doador.abo, doador.rh, abo, rh);
    }

    @Override
    public String toString() {
        String sinal;
        if (rh == FatorRh.POSITIVO) {
            sinal = "+";
        } else {
            sinal = "-";
        }
        return abo + sinal;
    }
}