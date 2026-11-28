package com.hemotrack.backend.expedicao.negocio.aplicacao;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoResumo;
import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoProcessavelException;
import com.hemotrack.backend.expedicao.apresentacao.RotaResponse;
import com.hemotrack.backend.expedicao.dados.MapaTransporte;
import com.hemotrack.backend.expedicao.negocio.dominio.GrafoTransporte;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

/**
 * HU07: planeja a distribuicao das bolsas do hemocentro ate o hospital.
 * A rota e calculada na hora (Dijkstra no MapaTransporte), nao fica salva.
 */
@Service
public class RotaService {

    // 422: o pedido esta certo, mas os dados cadastrados nao permitem calcular a rota.

    // Requisicao e Acesso pelas interfaces publicas deles, nao pelos repositorios
    private final RequisicaoService requisicoes;
    private final InstituicaoService instituicoes;
    private final MapaTransporte mapa;

    public RotaService(RequisicaoService requisicoes,
                       InstituicaoService instituicoes,
                       MapaTransporte mapa) {
        this.requisicoes = requisicoes;
        this.instituicoes = instituicoes;
        this.mapa = mapa;
    }

    public RotaResponse planejar(Long requisicaoId) {
        Requisicao requisicao = requisicoes.carregar(requisicaoId);

        // cenario 2: so distribui depois que as bolsas foram selecionadas (HU06 deixa a requisicao ALOCADA).
        if (requisicao.getStatus() != StatusRequisicao.ALOCADA) {
            throw ConflitoException.transicaoInvalida("A rota só pode ser planejada para requisição ALOCADA (bolsas já selecionadas)");
        }

        return calcularRota(requisicao);
    }

    /**
     * Calcula a rota da requisicao sem checar o status.
     * Usada pelo planejar (HU07) e pelo monitoramento do transporte (HU08).
     */
    public RotaResponse calcularRota(Requisicao requisicao) {
        // origem e destino vem da propria requisicao, nunca do cliente.
        InstituicaoResumo hemocentro = instituicoes.resumo(requisicao.getHemocentroId());
        InstituicaoResumo hospital = instituicoes.resumo(requisicao.getHospitalId());

        String origem = localizarNoMapa(hemocentro);
        String destino = localizarNoMapa(hospital);

        GrafoTransporte.Rota rota = mapa.calcularRota(origem, destino)
            .orElseThrow(() -> NaoProcessavelException.semRota(origem, destino));

        // distancia ate cada parada: um trecho do caminho minimo tambem e minimo,
        // entao o proprio Dijkstra da origem ate o local responde.
        List<Double> kmAcumulado = new ArrayList<>();
        for (String local : rota.locais()) {
            kmAcumulado.add(mapa.calcularRota(origem, local).orElseThrow().pesoTotal());
        }

        return new RotaResponse(
            requisicao.getId(),
            new RotaResponse.Ponto(hemocentro.id(), hemocentro.razaoSocial(), origem),
            new RotaResponse.Ponto(hospital.id(), hospital.razaoSocial(), destino),
            rota.locais(),
            kmAcumulado,
            rota.pesoTotal()
        );
    }

    // o municipio do cadastro e texto livre; o mapa devolve o nome oficial ou vazio.
    private String localizarNoMapa(InstituicaoResumo instituicao) {
        return mapa.localizar(instituicao.municipio())
            .orElseThrow(() -> NaoProcessavelException.municipioForaDoMapa(instituicao.municipio(), instituicao.razaoSocial()));
    }
}
