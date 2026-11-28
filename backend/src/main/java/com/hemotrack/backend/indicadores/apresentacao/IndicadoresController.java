package com.hemotrack.backend.indicadores.apresentacao;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hemotrack.backend.indicadores.negocio.aplicacao.IndicadoresService;

// HU09: painel de indicadores da operacao (qualquer usuario autenticado)
@RestController
@RequestMapping("/indicadores")
public class IndicadoresController {

    private final IndicadoresService service;

    IndicadoresController(IndicadoresService service) {
        this.service = service;
    }

    @GetMapping
    IndicadoresResponse mostrar() {
        return service.calcular();
    }
}
