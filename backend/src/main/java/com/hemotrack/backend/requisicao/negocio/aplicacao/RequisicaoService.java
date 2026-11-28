package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;

// note(mig): talvez devemos criar exceptions em vez de mandar uma resposta http direto do service, por enquanto deixei assim.
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;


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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Volume da requisição deve ser maior que zero");
        }
        return telemetria.observar("criacao", () -> {
            Requisicao salva = repository.save(requisicao);
            telemetria.requisicaoCriada();
            return salva;
        });
    }

    public Requisicao buscarPorId(Long id) {
        return telemetria.consultar(() -> repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisição não encontrada")));
    }

    public Requisicao atualizar(Requisicao novaRequisicao, Long id) {
        Requisicao requisicao = buscarPorId(id);

        // so requisicao ABERTA pode ser alterada; depois de aceita/recusada/atendida, ela esta fechada.
        if (requisicao.getStatus() != StatusRequisicao.ABERTA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Requisição não está aberta");
        }

        // note(mig): no momento só atualizamos a prioridade. temos que pensar melhor sobre isso no desenho da API.
        requisicao.setPrioridade(novaRequisicao.getPrioridade());
        return repository.save(requisicao);
    }

    public Requisicao aceitar(Long id, Long hemocentroId) {
    Requisicao requisicao = buscarPorId(id);
    if (requisicao.getStatus() != StatusRequisicao.ABERTA) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Requisição não está aberta");
    }
    requisicao.setStatus(StatusRequisicao.ACEITA);
    requisicao.setHemocentroId(hemocentroId);
    return repository.save(requisicao);
}
    
    public Requisicao recusar(String motivoRecusa, Long id) {
        Requisicao requisicao = buscarPorId(id);
        
        // podemos recusar uma requisicao apenas se ela estiver aberta.
        if (requisicao.getStatus() != StatusRequisicao.ABERTA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Requisição não está aberta");
        }
        
        // motivo da recusa é obrigatorio.
        if (motivoRecusa == null || motivoRecusa.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Motivo da recusa é obrigatório");
        }

        requisicao.setMotivoRecusa(motivoRecusa);
        requisicao.setStatus(StatusRequisicao.RECUSADA);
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
