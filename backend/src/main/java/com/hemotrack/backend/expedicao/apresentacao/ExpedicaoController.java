package com.hemotrack.backend.expedicao.apresentacao;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.expedicao.negocio.aplicacao.MonitoramentoService;
import com.hemotrack.backend.expedicao.negocio.aplicacao.RotaService;
import com.hemotrack.backend.expedicao.negocio.aplicacao.TransporteService;
import com.hemotrack.backend.requisicao.apresentacao.RequisicaoResponse;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;

// Expedicao: rota, despacho, recebimento e monitoramento do lote de uma requisicao.
// Mesmas URLs de antes (/requisicoes/{id}/...): as rotas so mudaram de controller,
// para a apresentacao de cada contexto chamar apenas os casos de uso do proprio contexto.
@RestController
@RequestMapping("/requisicoes")
public class ExpedicaoController {

    private final RotaService rotaService;
    private final TransporteService transporteService;
    private final MonitoramentoService monitoramentoService;

    ExpedicaoController(RotaService rotaService, TransporteService transporteService,
                        MonitoramentoService monitoramentoService) {
        this.rotaService = rotaService;
        this.transporteService = transporteService;
        this.monitoramentoService = monitoramentoService;
    }

    // HU07: rota do hemocentro ate o hospital; so para requisicao ALOCADA
    @GetMapping("/{id}/rota")
    RotaResponse planejarRota(@PathVariable Long id) {
        return rotaService.planejar(id);
    }

    // HU08: hemocentro despacha o lote; ALOCADA -> EM_TRANSITO
    @PatchMapping("/{id}/enviar")
    RequisicaoResponse enviar(@PathVariable Long id) {
        return RequisicaoResponse.de(transporteService.enviar(id));
    }

    // HU08: hospital confirma o recebimento; EM_TRANSITO -> ATENDIDA ("Entregue")
    @PatchMapping("/{id}/receber")
    RequisicaoResponse receber(@PathVariable Long id) {
        return RequisicaoResponse.de(transporteService.receber(id));
    }

    // HU07/HU08: bolsas reservadas para a requisicao (o lote)
    @GetMapping("/{id}/bolsas")
    List<Hemocomponente> listarBolsas(@PathVariable Long id) {
        return transporteService.listarBolsas(id);
    }

    // HU08: status, localizacao e temperatura simuladas do transporte em andamento
    @GetMapping("/{id}/monitoramento")
    MonitoramentoResponse monitorar(@PathVariable Long id) {
        return monitoramentoService.monitorar(id);
    }
}