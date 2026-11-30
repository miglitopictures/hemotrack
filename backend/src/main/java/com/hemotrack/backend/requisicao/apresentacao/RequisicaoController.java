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
import org.springframework.web.bind.annotation.RestController;

import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemotrack.backend.requisicao.negocio.aplicacao.SelecaoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;

import jakarta.validation.Valid;

@RestController  
@RequestMapping("/requisicoes")
public class RequisicaoController {
 
    private final RequisicaoService service;
    private final SelecaoService selecaoService;

    // instâncias injetadas pelo Spring no controller
    RequisicaoController(RequisicaoService service, SelecaoService selecaoService) {
        this.service = service;
        this.selecaoService = selecaoService;
    }

    
    // Rotas da nossa API de requisicoes

    // listar as requisicoes que a instituicao do token pode ver (#17).
    // ?hospitalId deixou de ser lido: quem decide o filtro e o token.
    @GetMapping("")
    List<RequisicaoResponse> mostrarTodas(@AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return RequisicaoResponse.de(service.listarTodos(autenticado));
    }

    // criar nova requisicao (so hospital, para si mesmo)
    @PostMapping("")
    RequisicaoResponse criarRequisicao(@AuthenticationPrincipal UsuarioAutenticado autenticado,
                                       @Valid @RequestBody CriarRequisicaoRequest corpo) {
        return RequisicaoResponse.de(service.salvar(corpo.paraRequisicao(), autenticado));
    }

    // retorna uma requisicao, com id indicado (404 se nao for visivel para quem pede)
    @GetMapping("/{id}")
    RequisicaoResponse mostrarUma(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        return RequisicaoResponse.de(service.buscarPorId(id, autenticado));
    }

    // alterar a prioridade de uma requisicao {id} (so enquanto ABERTA, so o hospital dono)
    @PutMapping("/{id}")
    RequisicaoResponse atualizarRequisicao(@AuthenticationPrincipal UsuarioAutenticado autenticado,
                                           @Valid @RequestBody AlterarPrioridadeRequest corpo, @PathVariable Long id) {
        return RequisicaoResponse.de(service.alterarPrioridade(id, corpo.prioridade(), autenticado));
    }

    // aceitar uma requisicao {id}: so se o hemocentro tem estoque compativel (HU05, #65).
    // o hemocentro e o do token (#17); ?hemocentroId deixou de ser lido.
    @PostMapping("/{id}/aceitar")
    RequisicaoResponse aceitarRequisicao(@AuthenticationPrincipal UsuarioAutenticado autenticado,
                                         @PathVariable Long id) {
        return RequisicaoResponse.de(selecaoService.aceitar(id, autenticado));
    }

    // recusar uma requisicao {id}: so hemocentro, e quem recusa e a instituicao do token (#17)
    @PostMapping("/{id}/recusar")
    RequisicaoResponse recusarRequisicao(@AuthenticationPrincipal UsuarioAutenticado autenticado,
                                         @RequestBody RecusaRequest body, @PathVariable Long id) {
        return RequisicaoResponse.de(service.recusar(body.getMotivoRecusa(), id, autenticado));
    }


    // HU05/HU06: bolsas compativeis do estoque do hemocentro do token, validade mais proxima primeiro
    @GetMapping("/{id}/compativeis")
    List<BolsaDoEstoque> listarCompativeis(@AuthenticationPrincipal UsuarioAutenticado autenticado,
                                           @PathVariable Long id) {
        return selecaoService.listarCompativeis(id, autenticado);
    }

    // HU06: reserva as bolsas escolhidas e marca a requisicao como ALOCADA (so o hemocentro que aceitou)
    @PatchMapping("/{id}/alocar")
    RequisicaoResponse alocar(@AuthenticationPrincipal UsuarioAutenticado autenticado,
                              @PathVariable Long id, @Valid @RequestBody AlocacaoRequest body) {
        return RequisicaoResponse.de(selecaoService.alocar(id, body.hemocomponenteIds(), autenticado));
    }

    // deletar uma requisicao {id} (so o hospital dono)
    @DeleteMapping("/{id}")
    void deletarRequisicao(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        service.remover(id, autenticado);
    }

}
