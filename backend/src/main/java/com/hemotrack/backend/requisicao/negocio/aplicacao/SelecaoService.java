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
import com.hemotrack.backend.compartilhado.excecoes.DadosInvalidosException;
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
 * HU05/HU06: consulta o estoque compativel para aceitar uma requisicao (#65),
 * seleciona as bolsas e reserva as escolhidas pelo hemocentro.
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

        // HU05/HU06: bolsas do hemocentro que servem para a requisicao, validade mais proxima primeiro (FEFO).
    // ABERTA: o hemocentro que esta analisando informa quem e (#65: ve o estoque antes de aceitar).
    // ACEITA: vale o hemocentro que aceitou; o informado e ignorado.
    public List<BolsaDoEstoque> listarCompativeis(Long requisicaoId, Long hemocentroInformado) {
        Requisicao requisicao = buscarRequisicao(requisicaoId);
        Long hemocentroId = hemocentroDaConsulta(requisicao, hemocentroInformado);
        return compativeisNoHemocentro(requisicao, hemocentroId);
    }

    // HU05 (#65): o service soma o volume das bolsas que servem (mesmo filtro da lista)
    // e a raiz decide: status primeiro (409), depois o estoque (422).
    @Transactional
    public Requisicao aceitar(Long requisicaoId, Long hemocentroId) {
        Requisicao requisicao = buscarRequisicao(requisicaoId);
        Volume disponivel = volumeTotal(compativeisNoHemocentro(requisicao, hemocentroId));

        requisicao.aceitar(hemocentroId, disponivel);
        return requisicaoRepository.save(requisicao);
    }

    private List<BolsaDoEstoque> compativeisNoHemocentro(Requisicao requisicao, Long hemocentroId) {
        LocalDate hoje = LocalDate.now(relogio);

        List<BolsaDoEstoque> compativeis = new ArrayList<>();
        for (BolsaDoEstoque b : estoque.disponiveisNoHemocentro(hemocentroId)) {
            if (servePara(b, requisicao, hoje)) {
                compativeis.add(b);
            }
        }

        compativeis.sort(Comparator.comparing(BolsaDoEstoque::dataValidade));
        return compativeis;
    }

    // soma dos volumes; null quando nao ha bolsa (Volume nao aceita zero, I1)
    private Volume volumeTotal(List<BolsaDoEstoque> bolsas) {
        Volume total = null;
        for (BolsaDoEstoque b : bolsas) {
            Volume volumeDaBolsa = new Volume(b.volumeMl());
            if (total == null) {
                total = volumeDaBolsa;
            } else {
                total = total.somar(volumeDaBolsa);
            }
        }
        return total;
    }

    private Long hemocentroDaConsulta(Requisicao requisicao, Long hemocentroInformado) {
        if (requisicao.getStatus() == StatusRequisicao.ACEITA) {
            return requisicao.getHemocentroId();
        }
        if (requisicao.getStatus() == StatusRequisicao.ABERTA) {
            if (hemocentroInformado == null) {
                throw new DadosInvalidosException("hemocentroId",
                    "Informe o hemocentro para consultar o estoque compatível");
            }
            return hemocentroInformado;
        }
        throw ConflitoException.transicaoInvalida("Requisição não está aberta nem aceita");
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

    private Requisicao buscarRequisicao(Long id) {
        return requisicaoRepository.findById(id)
            .orElseThrow(NaoEncontradoException::requisicao);
    }

    private Requisicao buscarRequisicaoAceita(Long id) {
        Requisicao requisicao = buscarRequisicao(id);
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
