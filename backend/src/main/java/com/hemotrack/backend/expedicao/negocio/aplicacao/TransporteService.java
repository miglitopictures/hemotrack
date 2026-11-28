package com.hemotrack.backend.expedicao.negocio.aplicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsasDoEstoque;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;

/**
 * HU08: transporte do lote. O hemocentro despacha (ALOCADA -> EM_TRANSITO) e o hospital
 * confirma o recebimento (EM_TRANSITO -> ATENDIDA, o "Entregue" da historia).
 *
 * A Expedicao coordena: a Requisicao muda o proprio status e o Estoque muda as proprias bolsas,
 * cada um pela sua interface publica.
 */
@Service
public class TransporteService {

    private final RequisicaoService requisicoes;
    private final BolsasDoEstoque estoque;
    private final Clock relogio;

    public TransporteService(RequisicaoService requisicoes,
                             BolsasDoEstoque estoque,
                             Clock relogio) {
        this.requisicoes = requisicoes;
        this.estoque = estoque;
        this.relogio = relogio;
    }

    // despacha o lote: a raiz confere a I2 (so ALOCADA) antes de qualquer bolsa mudar.
    @Transactional
    public Requisicao enviar(Long requisicaoId) {
        Requisicao requisicao = requisicoes.despachar(requisicaoId, Instant.now(relogio));
        estoque.despacharLote(requisicaoId);
        return requisicao;
    }

    // cenario 3: entrega registrada -> transporte finalizado e requisicao "Entregue".
    // as bolsas passam para o estoque do hospital e continuam RESERVADAS ate a transfusao.
    @Transactional
    public Requisicao receber(Long requisicaoId) {
        Requisicao requisicao = requisicoes.confirmarRecebimento(requisicaoId, Instant.now(relogio));
        estoque.entregarLote(requisicaoId, requisicao.getHospitalId());
        return requisicao;
    }

    // bolsas reservadas para a requisicao (o lote), em qualquer etapa
    public List<BolsaDoEstoque> listarBolsas(Long requisicaoId) {
        requisicoes.carregar(requisicaoId); // 404 se a requisicao nao existe
        return estoque.lote(requisicaoId);
    }
}
