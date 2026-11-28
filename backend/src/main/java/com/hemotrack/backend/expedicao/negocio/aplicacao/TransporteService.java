package com.hemotrack.backend.expedicao.negocio.aplicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.estoque.dados.HemocomponenteRepository;
import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;

/**
 * HU08: transporte do lote. O hemocentro despacha (ALOCADA -> EM_TRANSITO) e o hospital
 * confirma o recebimento (EM_TRANSITO -> ATENDIDA, o "Entregue" da historia).
 */
@Service
public class TransporteService {

    private final RequisicaoRepository requisicaoRepository;
    private final HemocomponenteRepository hemocomponenteRepository;
    private final Clock relogio;

    public TransporteService(RequisicaoRepository requisicaoRepository,
                             HemocomponenteRepository hemocomponenteRepository,
                             Clock relogio) {
        this.requisicaoRepository = requisicaoRepository;
        this.hemocomponenteRepository = hemocomponenteRepository;
        this.relogio = relogio;
    }

        // despacha o lote: a raiz confere a I2 (so ALOCADA) antes de qualquer bolsa mudar.
    @Transactional
    public Requisicao enviar(Long requisicaoId) {
        Requisicao requisicao = buscar(requisicaoId);
        requisicao.despachar(Instant.now(relogio));

        List<Hemocomponente> bolsas = hemocomponenteRepository.findByRequisicaoAlocadaId(requisicaoId);
        for (Hemocomponente bolsa : bolsas) {
            bolsa.setEmTransito(true);
        }
        hemocomponenteRepository.saveAll(bolsas);
        return requisicaoRepository.save(requisicao);
    }

    // cenario 3: entrega registrada -> transporte finalizado e requisicao "Entregue".
    // as bolsas passam para o estoque do hospital e continuam RESERVADAS ate a transfusao.
    @Transactional
    public Requisicao receber(Long requisicaoId) {
        Requisicao requisicao = buscar(requisicaoId);
        requisicao.confirmarRecebimento(Instant.now(relogio));

        List<Hemocomponente> bolsas = hemocomponenteRepository.findByRequisicaoAlocadaId(requisicaoId);
        for (Hemocomponente bolsa : bolsas) {
            bolsa.setEmTransito(false);
            bolsa.setInstituicaoAtualId(requisicao.getHospitalId());
        }
        hemocomponenteRepository.saveAll(bolsas);
        return requisicaoRepository.save(requisicao);
    }

    // bolsas reservadas para a requisicao (o lote), em qualquer etapa
    public List<Hemocomponente> listarBolsas(Long requisicaoId) {
        buscar(requisicaoId);
        return hemocomponenteRepository.findByRequisicaoAlocadaId(requisicaoId);
    }

    private Requisicao buscar(Long requisicaoId) {
        return requisicaoRepository.findById(requisicaoId)
            .orElseThrow(NaoEncontradoException::requisicao);
    }
}
