package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;


@Service 
public class RequisicaoService {
    private final RequisicaoRepository repository;
    private final TelemetriaService telemetria;

    public RequisicaoService(RequisicaoRepository repository, TelemetriaService telemetria) {
        this.repository = repository;
        this.telemetria = telemetria;
    }

    // a requisicao ja chega valida: nasce pelo construtor de dominio (o Volume garante a I1)
    public Requisicao salvar(Requisicao requisicao) {
        return telemetria.observar("criacao", () -> {
            Requisicao salva = repository.save(requisicao);
            telemetria.requisicaoCriada();
            return salva;
        });
    }

    public Requisicao buscarPorId(Long id) {
        return telemetria.consultar(() -> repository.findById(id)
            .orElseThrow(NaoEncontradoException::requisicao));
    }

    // I4 fica na raiz: so requisicao ABERTA muda de prioridade
    public Requisicao alterarPrioridade(Long id, Prioridade novaPrioridade) {
        Requisicao requisicao = buscarPorId(id);
        requisicao.alterarPrioridade(novaPrioridade);
        return repository.save(requisicao);
    }

    // I2 fica na raiz: ABERTA -> ACEITA
    public Requisicao aceitar(Long id, Long hemocentroId) {
        Requisicao requisicao = buscarPorId(id);
        // TEMPORARIO: no passo 2 o aceite vai para o SelecaoService, com o volume real do estoque (#65)
        requisicao.aceitar(hemocentroId, requisicao.pedido().volume());
        return repository.save(requisicao);
    }

    // I2 e I3 ficam na raiz: ABERTA -> RECUSADA, sempre com motivo
    public Requisicao recusar(String motivoRecusa, Long id) {
        Requisicao requisicao = buscarPorId(id);
        requisicao.recusar(motivoRecusa);
        return repository.save(requisicao);
    }


    public List<Requisicao> listarTodos(Long hospitalId) {
    return telemetria.consultar(() -> hospitalId != null
        ? repository.findByHospitalId(hospitalId) : repository.findAll());
}

    // ---------- interface publica para os outros contextos (Expedicao, Indicadores) ----------
    // leituras sem a telemetria de consulta: a metrica hemotrack.requisicoes.consulta mede so a API de requisicoes.

    public Requisicao carregar(Long id) {
        return repository.findById(id).orElseThrow(NaoEncontradoException::requisicao);
    }

    public List<Requisicao> todas() {
        return repository.findAll();
    }

    // HU08: I2 fica na raiz: ALOCADA -> EM_TRANSITO
    public Requisicao despachar(Long id, Instant quando) {
        Requisicao requisicao = carregar(id);
        requisicao.despachar(quando);
        return repository.save(requisicao);
    }

    // HU08: I2 fica na raiz: EM_TRANSITO -> ATENDIDA
    public Requisicao confirmarRecebimento(Long id, Instant quando) {
        Requisicao requisicao = carregar(id);
        requisicao.confirmarRecebimento(quando);
        return repository.save(requisicao);
    }

    public  void remover(Long id) {
        Requisicao requisicao = buscarPorId(id);
        repository.delete(requisicao);
    }
}
