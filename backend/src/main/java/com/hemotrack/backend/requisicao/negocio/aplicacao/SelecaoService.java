package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.compartilhado.Validade;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.estoque.dados.HemocomponenteRepository;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.BolsaReservada;
import com.hemotrack.backend.requisicao.negocio.dominio.Compatibilidade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.TipoSanguineo;
import com.hemotrack.backend.requisicao.negocio.dominio.Volume;

/**
 * HU06: seleciona hemocomponentes compativeis para uma requisicao aceita
 * e reserva os escolhidos pelo hemocentro.
 */
@Service
public class SelecaoService {
    private final RequisicaoRepository requisicaoRepository;
    private final HemocomponenteRepository hemocomponenteRepository;
    private final Clock relogio; // "hoje" vem do relogio da aplicacao (RelogioConfig), nao do computador

    public SelecaoService(RequisicaoRepository requisicaoRepository,
                          HemocomponenteRepository hemocomponenteRepository,
                          Clock relogio) {
        this.requisicaoRepository = requisicaoRepository;
        this.hemocomponenteRepository = hemocomponenteRepository;
        this.relogio = relogio;
    }

    // bolsas do hemocentro que servem para a requisicao, validade mais proxima primeiro (FEFO).
    public List<Hemocomponente> listarCompativeis(Long requisicaoId) {
        Requisicao requisicao = buscarRequisicaoAceita(requisicaoId);
        LocalDate hoje = LocalDate.now(relogio);

        List<Hemocomponente> doEstoque = hemocomponenteRepository.findByInstituicaoAtualIdAndStatus(
            requisicao.getHemocentroId(), StatusHemocomponente.DISPONIVEL);

        List<Hemocomponente> compativeis = new ArrayList<>();
        for (Hemocomponente h : doEstoque) {
            if (servePara(h, requisicao, hoje)) {
                compativeis.add(h);
            }
        }

        compativeis.sort(Comparator.comparing(Hemocomponente::getDataValidade));
        return compativeis;
    }

        // caso de uso da HU06: a raiz decide se as bolsas servem (I5, I6, I7, tudo ou nada);
    // o Estoque so grava a reserva depois que a raiz aceitou.
    @Transactional
    public Requisicao alocar(Long requisicaoId, List<Long> hemocomponenteIds) {
        Requisicao requisicao = buscarRequisicaoAceita(requisicaoId);
        LocalDate hoje = LocalDate.now(relogio);

        List<Hemocomponente> selecionados = hemocomponenteRepository.findAllById(hemocomponenteIds);
        if (selecionados.size() != hemocomponenteIds.size()) {
            throw NaoEncontradoException.hemocomponente();
        }

        // "bolsa livre" e regra do Estoque: reservada, descartada ou transfundida nao entra
        List<BolsaReservada> bolsas = new ArrayList<>();
        for (Hemocomponente h : selecionados) {
            if (h.getStatus() != StatusHemocomponente.DISPONIVEL) {
                throw ConflitoException.bolsaNaoServe("Hemocomponente " + h.getId() + " não está disponível ou não é compatível");
            }
            bolsas.add(comoBolsaReservada(h));
        }

        requisicao.alocar(bolsas, hoje);

        for (Hemocomponente h : selecionados) {
            h.setStatus(StatusHemocomponente.RESERVADO);
            h.setRequisicaoAlocadaId(requisicao.getId());
        }
        hemocomponenteRepository.saveAll(selecionados);
        return requisicaoRepository.save(requisicao);
    }

    // a bolsa do Estoque vista pela Requisicao, no momento da alocacao
    private BolsaReservada comoBolsaReservada(Hemocomponente h) {
        return new BolsaReservada(h.getId(), h.getInstituicaoAtualId(), h.getTipo(),
            new TipoSanguineo(h.getAbo(), h.getRh()), new Volume(h.getVolumeMl()),
            new Validade(h.getDataValidade()));
    }

    private Requisicao buscarRequisicaoAceita(Long id) {
        Requisicao requisicao = requisicaoRepository.findById(id)
            .orElseThrow(NaoEncontradoException::requisicao);

        if (requisicao.getStatus() != StatusRequisicao.ACEITA) {
            throw ConflitoException.transicaoInvalida("Requisição não está aceita");
        }
        return requisicao;
    }

    // mesmo tipo, disponivel (nao reservada e nao vencida) e compativel em ABO/Rh.
    private boolean servePara(Hemocomponente h, Requisicao requisicao, LocalDate hoje) {
        if (h.getTipo() != requisicao.getTipo()) {
            return false;
        }
        if (!h.estaDisponivel(hoje)) {
            return false;
        }
        return Compatibilidade.podeReceber(requisicao.getTipo(),
            h.getAbo(), h.getRh(), requisicao.getAbo(), requisicao.getRh());
    }
}