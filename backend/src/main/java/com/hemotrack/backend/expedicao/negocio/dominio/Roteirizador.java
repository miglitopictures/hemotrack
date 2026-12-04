package com.hemotrack.backend.expedicao.negocio.dominio;

import java.util.List;
import java.util.Optional;

public class Roteirizador {

    public record RotaDeVisitas(List<String> ordem, List<String> caminho, double distanciaTotal) {
    }

    public Roteirizador(GrafoTransporte grafo) {
    }

    public Optional<RotaDeVisitas> calcular(String origem, List<String> destinos) {
        return Optional.empty();
    }
}