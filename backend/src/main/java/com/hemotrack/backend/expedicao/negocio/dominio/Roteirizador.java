package com.hemotrack.backend.expedicao.negocio.dominio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Roteirizador {

    public record RotaDeVisitas(List<String> ordem, List<String> caminho, double distanciaTotal) {
        public RotaDeVisitas {
            ordem = List.copyOf(ordem);
            caminho = List.copyOf(caminho);
        }
    }

    private final GrafoTransporte grafo;

    public Roteirizador(GrafoTransporte grafo) {
        this.grafo = Objects.requireNonNull(grafo, "O grafo não pode ser nulo");
    }

    /**
     * Complexidade: O(n² · (V + E) log V), com n destinos, V locais e E conexões. A heurística dá
     * n passos; em cada passo calcula o caminho mínimo (Dijkstra, O((V + E) log V)) do ponto atual
     * até cada destino ainda não visitado, no total n + (n - 1) + ... + 1 = n(n + 1)/2 chamadas ao
     * Dijkstra. Escolher sempre o mais próximo é uma decisão gulosa: a ordem final é boa, mas não é
     * garantidamente a de menor distância total. Em caso de empate, vence o destino que aparece
     * primeiro na lista.
     */
    public Optional<RotaDeVisitas> calcular(String origem, List<String> destinos) {
        Objects.requireNonNull(origem, "A origem não pode ser nula");
        Objects.requireNonNull(destinos, "A lista de destinos não pode ser nula");

        if (destinos.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos um destino");
        }

        List<String> pendentes = new ArrayList<>(destinos);
        List<String> ordem = new ArrayList<>();
        List<String> caminho = new ArrayList<>(List.of(origem));
        double distanciaTotal = 0;
        String atual = origem;

        while (!pendentes.isEmpty()) {
            int escolhido = -1;
            GrafoTransporte.Rota melhor = null;

            for (int i = 0; i < pendentes.size(); i++) {
                Optional<GrafoTransporte.Rota> trecho = grafo.calcularCaminhoMinimo(atual, pendentes.get(i));

                if (trecho.isPresent() && (melhor == null || trecho.get().pesoTotal() < melhor.pesoTotal())) {
                    melhor = trecho.get();
                    escolhido = i;
                }
            }

            if (melhor == null) {
                return Optional.empty();
            }

            atual = pendentes.remove(escolhido);
            ordem.add(atual);
            caminho.addAll(melhor.locais().subList(1, melhor.locais().size()));
            distanciaTotal += melhor.pesoTotal();
        }

        return Optional.of(new RotaDeVisitas(ordem, caminho, distanciaTotal));
    }
}