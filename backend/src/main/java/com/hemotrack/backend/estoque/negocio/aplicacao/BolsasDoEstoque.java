package com.hemotrack.backend.estoque.negocio.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.estoque.dados.BolsaRepository;
import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;

/**
 * Interface publica do Estoque para os outros contextos.
 *
 * Requisicao, Expedicao e Indicadores nao acessam o BolsaRepository: pedem ao Estoque
 * por aqui. Assim a regra de "bolsa livre" e as mudancas na bolsa (reservar, despachar, entregar)
 * ficam dentro do contexto dono da bolsa.
 */
@Service
public class BolsasDoEstoque {

    private final BolsaRepository bolsas;

    public BolsasDoEstoque(BolsaRepository bolsas) {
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
        List<Bolsa> encontradas = bolsas.findAllById(ids);
        if (encontradas.size() != ids.size()) {
            throw NaoEncontradoException.hemocomponente();
        }
        for (Bolsa h : encontradas) {
            if (h.getStatus() != StatusHemocomponente.DISPONIVEL) {
                throw ConflitoException.bolsaNaoServe("Hemocomponente " + h.getId() + " não está disponível ou não é compatível");
            }
        }
        return BolsaDoEstoque.de(encontradas);
    }

    // HU06: chamado depois que a Requisicao aceitou as bolsas (I5, I6, I7)
    @Transactional
    public void reservar(List<Long> ids, Long requisicaoId) {
        List<Bolsa> selecionadas = bolsas.findAllById(ids);
        for (Bolsa h : selecionadas) {
            h.reservarPara(requisicaoId);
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
        List<Bolsa> lote = bolsas.findByRequisicaoAlocadaId(requisicaoId);
        for (Bolsa h : lote) {
            h.despachar();
        }
        bolsas.saveAll(lote);
    }

    // HU08: o lote chegou; as bolsas vao para o estoque do hospital e seguem RESERVADAS ate a transfusao
    @Transactional
    public void entregarLote(Long requisicaoId, Long hospitalId) {
        List<Bolsa> lote = bolsas.findByRequisicaoAlocadaId(requisicaoId);
        for (Bolsa h : lote) {
            h.entregarEm(hospitalId);
        }
        bolsas.saveAll(lote);
    }
}
