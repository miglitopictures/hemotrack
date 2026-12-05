package com.hemotrack.backend.expedicao.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoteirizadorTest {

    private GrafoTransporte grafo;
    private Roteirizador roteirizador;

    @BeforeEach
    void setUp() {
        grafo = new GrafoTransporte();
        grafo.adicionarConexaoBidirecional("Recife", "Olinda", 7);
        grafo.adicionarConexaoBidirecional("Recife", "Paulista", 17);
        grafo.adicionarConexaoBidirecional("Olinda", "Paulista", 12);
        grafo.adicionarConexaoBidirecional("Recife", "Jaboatão dos Guararapes", 18);
        grafo.adicionarConexaoBidirecional("Jaboatão dos Guararapes", "Vitória de Santo Antão", 40);
        grafo.adicionarConexaoBidirecional("Vitória de Santo Antão", "Gravatá", 35);
        grafo.adicionarConexaoBidirecional("Gravatá", "Caruaru", 50);
        grafo.adicionarConexaoBidirecional("Caruaru", "Garanhuns", 100);
        roteirizador = new Roteirizador(grafo);
    }

    private Roteirizador.RotaDeVisitas calcular(String origem, String... destinos) {
        return roteirizador.calcular(origem, List.of(destinos)).orElseThrow();
    }

    @Nested
    @DisplayName("ordem de visita")
    class OrdemDeVisita {

        @Test
        void umDestinoEOCaminhoMinimo() {
            Roteirizador.RotaDeVisitas rota = calcular("Recife", "Caruaru");

            assertEquals(List.of("Caruaru"), rota.ordem());
            assertEquals(List.of("Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão", "Gravatá", "Caruaru"),
                         rota.caminho());
            assertEquals(143.0, rota.distanciaTotal());
        }

        @Test
        void visitaSempreOMaisProximo() {
            Roteirizador.RotaDeVisitas rota = calcular("Recife", "Caruaru", "Olinda", "Garanhuns");

            assertEquals(List.of("Olinda", "Caruaru", "Garanhuns"), rota.ordem());
            assertEquals(257.0, rota.distanciaTotal());
        }

        @Test
        void concatenaOsTrechosSemRepetirJuncoes() {
            Roteirizador.RotaDeVisitas rota = calcular("Recife", "Caruaru", "Olinda", "Garanhuns");

            assertEquals(List.of("Recife", "Olinda", "Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão",
                                 "Gravatá", "Caruaru", "Garanhuns"),
                         rota.caminho());
        }

        @Test
        void usaDistanciaDoGrafoENaoOrdemDaLista() {
            Roteirizador.RotaDeVisitas rota = calcular("Recife", "Paulista", "Olinda");

            assertEquals(List.of("Olinda", "Paulista"), rota.ordem());
            assertEquals(19.0, rota.distanciaTotal());
        }

        @Test
        void empateEscolheOPrimeiroDaLista() {
            GrafoTransporte empate = new GrafoTransporte();
            empate.adicionarConexaoBidirecional("Origem", "A", 5);
            empate.adicionarConexaoBidirecional("Origem", "B", 5);

            Roteirizador.RotaDeVisitas rota =
                new Roteirizador(empate).calcular("Origem", List.of("B", "A")).orElseThrow();

            assertEquals(List.of("B", "A"), rota.ordem());
            assertEquals(15.0, rota.distanciaTotal());
        }

        @Test
        void destinoIgualAOrigem() {
            Roteirizador.RotaDeVisitas rota = calcular("Recife", "Recife");

            assertEquals(0.0, rota.distanciaTotal());
            assertEquals(List.of("Recife"), rota.caminho());
        }
    }

    @Nested
    @DisplayName("falhas")
    class Falhas {

        @Test
        void destinoInalcancavelRetornaVazio() {
            grafo.adicionarLocal("Fernando de Noronha");

            assertTrue(roteirizador.calcular("Recife", List.of("Olinda", "Fernando de Noronha")).isEmpty());
        }

        @Test
        void localInexistenteLancaExcecao() {
            assertThrows(IllegalArgumentException.class, () -> roteirizador.calcular("Recife", List.of("Fortaleza")));
            assertThrows(IllegalArgumentException.class, () -> roteirizador.calcular("Fortaleza", List.of("Olinda")));
        }

        @Test
        void parametrosInvalidosLancamExcecao() {
            assertThrows(IllegalArgumentException.class, () -> roteirizador.calcular("Recife", List.of()));
            assertThrows(NullPointerException.class, () -> roteirizador.calcular("Recife", null));
            assertThrows(NullPointerException.class, () -> roteirizador.calcular(null, List.of("Olinda")));
            assertThrows(NullPointerException.class, () -> new Roteirizador(null));
        }
    }

    @Test
    void resultadoNaoPodeSerAlteradoPorFora() {
        List<String> destinos = new ArrayList<>(List.of("Olinda", "Caruaru"));
        Roteirizador.RotaDeVisitas rota = roteirizador.calcular("Recife", destinos).orElseThrow();

        destinos.add("Garanhuns");

        assertEquals(2, rota.ordem().size());
        assertThrows(UnsupportedOperationException.class, () -> rota.ordem().add("Paulista"));
        assertThrows(UnsupportedOperationException.class, () -> rota.caminho().add("Paulista"));
    }
}