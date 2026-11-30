package com.hemotrack.backend.expedicao.apresentacao;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;
import com.hemotrack.backend.estoque.negocio.aplicacao.BolsaDoEstoque;
import com.hemotrack.backend.expedicao.negocio.aplicacao.MonitoramentoService;
import com.hemotrack.backend.expedicao.negocio.aplicacao.RotaService;
import com.hemotrack.backend.expedicao.negocio.aplicacao.TransporteService;
import com.hemotrack.backend.requisicao.apresentacao.RequisicaoResponse;
import com.hemotrack.backend.requisicao.negocio.aplicacao.RequisicaoService;

// Expedicao: rota, despacho, recebimento e monitoramento do lote de uma requisicao.
// Mesmas URLs de antes (/requisicoes/{id}/...): as rotas so mudaram de controller,
// para a apresentacao de cada contexto chamar apenas os casos de uso do proprio contexto.
// Excecao (#17): antes de agir, pergunta a Requisicao (interface publica) se quem chama e parte dela.
@RestController
@RequestMapping("/requisicoes")
public class ExpedicaoController {

    private final RotaService rotaService;
    private final TransporteService transporteService;
    private final MonitoramentoService monitoramentoService;
    private final RequisicaoService requisicoes; // #17: quem pode agir sobre a requisicao

    ExpedicaoController(RotaService rotaService, TransporteService transporteService,
                        MonitoramentoService monitoramentoService, RequisicaoService requisicoes) {
        this.rotaService = rotaService;
        this.transporteService = transporteService;
        this.monitoramentoService = monitoramentoService;
        this.requisicoes = requisicoes;
    }

    // HU07: rota do hemocentro ate o hospital; so para requisicao ALOCADA (as duas partes veem)
    @GetMapping("/{id}/rota")
    RotaResponse planejarRota(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        requisicoes.conferirAcesso(id, autenticado);
        return rotaService.planejar(id);
    }

    // HU08: hemocentro despacha o lote; ALOCADA -> EM_TRANSITO (so o hemocentro que aceitou)
    @PatchMapping("/{id}/enviar")
    RequisicaoResponse enviar(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        requisicoes.conferirAcesso(id, autenticado, TipoInstituicao.HEMOCENTRO);
        return RequisicaoResponse.de(transporteService.enviar(id));
    }

    // HU08: hospital confirma o recebimento; EM_TRANSITO -> ATENDIDA ("Entregue") (so o hospital dono)
    @PatchMapping("/{id}/receber")
    RequisicaoResponse receber(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        requisicoes.conferirAcesso(id, autenticado, TipoInstituicao.HOSPITAL);
        return RequisicaoResponse.de(transporteService.receber(id));
    }

    // HU07/HU08: bolsas reservadas para a requisicao (o lote) (as duas partes veem)
    @GetMapping("/{id}/bolsas")
    List<BolsaDoEstoque> listarBolsas(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        requisicoes.conferirAcesso(id, autenticado);
        return transporteService.listarBolsas(id);
    }

    // HU08: status, localizacao e temperatura simuladas do transporte em andamento (as duas partes veem)
    @GetMapping("/{id}/monitoramento")
    MonitoramentoResponse monitorar(@AuthenticationPrincipal UsuarioAutenticado autenticado, @PathVariable Long id) {
        requisicoes.conferirAcesso(id, autenticado);
        return monitoramentoService.monitorar(id);
    }
}
