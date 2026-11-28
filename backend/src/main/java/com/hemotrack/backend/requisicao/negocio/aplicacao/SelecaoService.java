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
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsasDoEstoque;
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
 *
 * As bolsas vem do Estoque pela interface publica dele (BolsasDoEstoque), nunca pelo repositorio.
 */
@Service
public class SelecaoService {
    private final RequisicaoRepository requisicaoRepository;
    private final BolsasDoEstoque estoque;
    private final Clock relogio; // "hoje" vem do relogio da aplicacao (RelogioConfig), nao do computador

    public SelecaoService(RequisicaoRepository requisicaoRepository,
                          BolsasDoEstoque estoque,
                          Clock relogio) {
        this.requisicaoRepository = requisicaoRepository;
        this.estoque = estoque;
        this.relogio = relogio;
    }

    // bolsas do hemocentro que servem para a requisicao, validade mais proxima primeiro (FEFO).
    public List<BolsaDoEstoque> listarCompativeis(Long requisicaoId) {
        Requisicao requisicao = buscarRequisicaoAceita(requisicaoId);
        LocalDate hoje = LocalDate.now(relogio);

        List<BolsaDoEstoque> compativeis = new ArrayList<>();
        for (BolsaDoEstoque b : estoque.disponiveisNoHemocentro(requisicao.getHemocentroId())) {
            if (servePara(b, requisicao, hoje)) {
                compativeis.add(b);
            }
        }

        compativeis.sort(Comparator.comparing(BolsaDoEstoque::dataValidade));
        return compativeis;
    }

    // caso de uso da HU06: o Estoque diz se as bolsas estao livres; a raiz decide se servem
    // (I5, I6, I7, tudo ou nada); o Estoque so grava a reserva depois que a raiz aceitou.
    @Transactional
    public Requisicao alocar(Long requisicaoId, List<Long> hemocomponenteIds) {
        Requisicao requisicao = buscarRequisicaoAceita(requisicaoId);
        LocalDate hoje = LocalDate.now(relogio);

        List<BolsaReservada> bolsas = new ArrayList<>();
        for (BolsaDoEstoque b : estoque.livres(hemocomponenteIds)) {
            bolsas.add(comoBolsaReservada(b));
        }

        requisicao.alocar(bolsas, hoje);

        estoque.reservar(hemocomponenteIds, requisicao.getId());
        return requisicaoRepository.save(requisicao);
    }

    // a bolsa do Estoque vista pela Requisicao, no momento da alocacao
    private BolsaReservada comoBolsaReservada(BolsaDoEstoque b) {
        return new BolsaReservada(b.id(), b.instituicaoAtualId(), b.tipo(),
            new TipoSanguineo(b.abo(), b.rh()), new Volume(b.volumeMl()),
            new Validade(b.dataValidade()));
    }

    private Requisicao buscarRequisicaoAceita(Long id) {
        Requisicao requisicao = requisicaoRepository.findById(id)
            .orElseThrow(NaoEncontradoException::requisicao);

        if (requisicao.getStatus() != StatusRequisicao.ACEITA) {
            throw ConflitoException.transicaoInvalida("Requisição não está aceita");
        }
        return requisicao;
    }

    // mesmo tipo, nao vencida e compativel em ABO/Rh (o Estoque ja so manda as DISPONIVEIS).
    private boolean servePara(BolsaDoEstoque b, Requisicao requisicao, LocalDate hoje) {
        if (b.tipo() != requisicao.getTipo()) {
            return false;
        }
        if (new Validade(b.dataValidade()).venceuEm(hoje)) {
            return false;
        }
        return Compatibilidade.podeReceber(requisicao.getTipo(),
            b.abo(), b.rh(), requisicao.getAbo(), requisicao.getRh());
    }
}
