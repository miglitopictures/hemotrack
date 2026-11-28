package com.hemotrack.backend.acesso.negocio.aplicacao;

import com.hemotrack.backend.acesso.negocio.dominio.Instituicao;
import com.hemotrack.backend.acesso.negocio.dominio.StatusInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;

/**
 * A instituicao como os outros contextos a enxergam (Estoque e Expedicao).
 * So o que eles usam: nome e municipio (rota), tipo e status (quem pode mexer no estoque).
 */
public record InstituicaoResumo(Long id, String razaoSocial, String municipio,
                                TipoInstituicao tipo, StatusInstituicao status) {

    static InstituicaoResumo de(Instituicao i) {
        return new InstituicaoResumo(i.getId(), i.getRazaoSocial(), i.getMunicipio(), i.getTipo(), i.getStatus());
    }
}
