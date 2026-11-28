package com.hemotrack.backend.requisicao.apresentacao;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.expedicao.negocio.aplicacao.MonitoramentoService;
import com.hemotrack.backend.expedicao.negocio.aplicacao.RotaService;
import com.hemotrack.backend.expedicao.negocio.aplicacao.TransporteService;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.requisicao.negocio.aplicacao.SelecaoService;

import jakarta.validation.Valid;

@RestController  
@RequestMapping("/requisicoes")
public class RequisicaoController {
 
    private final RequisicaoService service;
    private final SelecaoService selecaoService;

    // instâncias injetadas pelo Spring no controller
    RequisicaoController(RequisicaoService service, SelecaoService selecaoService, RotaService rotaService,
                         TransporteService transporteService, MonitoramentoService monitoramentoService) {
        this.service = service;
        this.selecaoService = selecaoService;
    }

    
    // Rotas da nossa API de requisicoes

    // listar todas as requisicoes de trasfusao
    @GetMapping("")
    List<RequisicaoResponse> mostrarTodas(@RequestParam(required = false) Long hospitalId) {
        return RequisicaoResponse.de(service.listarTodos(hospitalId));
    }

    // criar nova requisicao
    @PostMapping("")
    RequisicaoResponse criarRequisicao(@Valid @RequestBody CriarRequisicaoRequest corpo) {
        return RequisicaoResponse.de(service.salvar(corpo.paraRequisicao()));
    }

    // retorna uma requisicao, com id indicado
    @GetMapping("/{id}")
    RequisicaoResponse mostrarUma(@PathVariable Long id) {
        return RequisicaoResponse.de(service.buscarPorId(id));
    }

    // alterar a prioridade de uma requisicao {id} (so enquanto ABERTA)
    @PutMapping("/{id}")
    RequisicaoResponse atualizarRequisicao(@Valid @RequestBody AlterarPrioridadeRequest corpo, @PathVariable Long id) {
        return RequisicaoResponse.de(service.alterarPrioridade(id, corpo.prioridade()));
    }

    // aceitar uma requisicao {id}
    @PostMapping("/{id}/aceitar")
    RequisicaoResponse aceitarRequisicao(@PathVariable Long id, @RequestParam Long hemocentroId) {
        return RequisicaoResponse.de(service.aceitar(id, hemocentroId));
    }

    // recusar uma requisicao {id}
    @PostMapping("/{id}/recusar")
    RequisicaoResponse recusarRequisicao(@RequestBody RecusaRequest body, @PathVariable Long id) {
        return RequisicaoResponse.de(service.recusar(body.getMotivoRecusa(), id));
    }


    // HU06: bolsas compativeis para uma requisicao aceita, validade mais proxima primeiro
    @GetMapping("/{id}/compativeis")
    List<Hemocomponente> listarCompativeis(@PathVariable Long id) {
        return selecaoService.listarCompativeis(id);
    }

    // HU06: reserva as bolsas escolhidas e marca a requisicao como ALOCADA
    @PatchMapping("/{id}/alocar")
    RequisicaoResponse alocar(@PathVariable Long id, @Valid @RequestBody AlocacaoRequest body) {
        return RequisicaoResponse.de(selecaoService.alocar(id, body.hemocomponenteIds()));
    }

    // deletar uma requisicao {id}
    @DeleteMapping("/{id}")
    void deletarRequisicao(@PathVariable Long id) {
        service.remover(id);
    }

}
