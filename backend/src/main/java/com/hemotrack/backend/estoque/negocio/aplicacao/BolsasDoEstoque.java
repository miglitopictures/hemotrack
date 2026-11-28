package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.estoque.dados.HemocomponenteRepository;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;

/**
 * Interface publica do Estoque para os outros contextos.
 *
 * Requisicao, Expedicao e Indicadores nao acessam o HemocomponenteRepository: pedem ao Estoque
 * por aqui. Assim a regra de "bolsa livre" e as mudancas na bolsa (reservar, despachar, entregar)
 * ficam dentro do contexto dono da bolsa.
 */
@Service
public class BolsasDoEstoque {

    private final HemocomponenteRepository bolsas;

    public BolsasDoEstoque(HemocomponenteRepository bolsas) {
        this.bolsas = bolsas;
    }

    // HU06: bolsas DISPONIVEIS que estao no hemocentro (inclui vencidas: quem decide se serve e a Requisicao)
    public List<BolsaDoEstoque> disponiveisNoHemocentro(Long hemocentroId) {
        return BolsaDoEstoque.de(bolsas.findByInstituicaoAtualIdAndStatus(hemocentroId, StatusHemocomponente.DISPONIVEL));
    }

    // HU09: bolsas DISPONIVEIS em qualquer instituicao
    public List<BolsaDoEstoque> disponiveis() {
        return BolsaDoEstoque.de(bolsas.findByStatus(StatusHemocomponente.DISPONIVEL));
    }

    // HU06: todas existem e estao livres (DISPONIVEL)? Tudo ou nada: uma que falhe barra o pedido.
    public List<BolsaDoEstoque> livres(List<Long> ids) {
        List<Hemocomponente> encontradas = bolsas.findAllById(ids);
        if (encontradas.size() != ids.size()) {
            throw NaoEncontradoException.hemocomponente();
        }
        for (Hemocomponente h : encontradas) {
            if (h.getStatus() != StatusHemocomponente.DISPONIVEL) {
                throw ConflitoException.bolsaNaoServe("Hemocomponente " + h.getId() + " não está disponível ou não é compatível");
            }
        }
        return BolsaDoEstoque.de(encontradas);
    }

    // HU06: chamado depois que a Requisicao aceitou as bolsas (I5, I6, I7)
    @Transactional
    public void reservar(List<Long> ids, Long requisicaoId) {
        List<Hemocomponente> selecionadas = bolsas.findAllById(ids);
        for (Hemocomponente h : selecionadas) {
            h.setStatus(StatusHemocomponente.RESERVADO);
            h.setRequisicaoAlocadaId(requisicaoId);
        }
        bolsas.saveAll(selecionadas);
    }

    // HU07/HU08: bolsas reservadas para a requisicao (o lote)
    public List<BolsaDoEstoque> lote(Long requisicaoId) {
        return BolsaDoEstoque.de(bolsas.findByRequisicaoAlocadaId(requisicaoId));
    }

    // HU08: o lote saiu do hemocentro
    @Transactional
    public void despacharLote(Long requisicaoId) {
        List<Hemocomponente> lote = bolsas.findByRequisicaoAlocadaId(requisicaoId);
        for (Hemocomponente h : lote) {
            h.setEmTransito(true);
        }
        bolsas.saveAll(lote);
    }

    // HU08: o lote chegou; as bolsas vao para o estoque do hospital e seguem RESERVADAS ate a transfusao
    @Transactional
    public void entregarLote(Long requisicaoId, Long hospitalId) {
        List<Hemocomponente> lote = bolsas.findByRequisicaoAlocadaId(requisicaoId);
        for (Hemocomponente h : lote) {
            h.setEmTransito(false);
            h.setInstituicaoAtualId(hospitalId);
        }
        bolsas.saveAll(lote);
    }
}
