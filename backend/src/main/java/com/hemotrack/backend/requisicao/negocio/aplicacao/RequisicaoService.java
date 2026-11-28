package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;

import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;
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

    public Requisicao salvar(Requisicao requisicao) {
        // volume zero ou negativo nao tem sentido clinico: rejeita antes de chegar ao banco.
        if (requisicao.getVolumeMl() <= 0) {
            throw RegraVioladaException.volumeInvalido();
        }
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
        requisicao.aceitar(hemocentroId);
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

    public  void remover(Long id) {
        Requisicao requisicao = buscarPorId(id);
        repository.delete(requisicao);
    }
}
