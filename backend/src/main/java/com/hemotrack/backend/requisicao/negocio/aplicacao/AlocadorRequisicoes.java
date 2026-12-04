package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.util.Objects;
import java.util.Optional;

import com.hemotrack.backend.estoque.negocio.aplicacao.EstoqueIndexado;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes.Operacao;
import com.hemotrack.backend.expedicao.negocio.dominio.GrafoTransporte;

public class AlocadorRequisicoes<B, R> {

    public enum Status { OK, FILA_VAZIA, SEM_COMPATIVEL, SEM_ROTA }

    public interface RegrasAlocacao<B, R> {

        long idBolsa(B bolsa);

        long idRequisicao(R requisicao);

        boolean podeAtender(B bolsa, R requisicao);

        String municipioDaBolsa(B bolsa);

        String municipioDoHospital(R requisicao);
    }

    public record Resultado<B, R>(Status status, R requisicao, B bolsa, GrafoTransporte.Rota rota) {

        public Resultado {
            Objects.requireNonNull(status, "O status não pode ser nulo");
        }

        static <B, R> Resultado<B, R> semAlocacao(Status status) {
            return new Resultado<>(status, null, null, null);
        }

        public boolean alocou() {
            return status == Status.OK;
        }
    }

    private final GrafoTransporte grafo;
    private final RegrasAlocacao<B, R> regras;

    public AlocadorRequisicoes(GrafoTransporte grafo, RegrasAlocacao<B, R> regras) {
        this.grafo = Objects.requireNonNull(grafo, "O grafo não pode ser nulo");
        this.regras = Objects.requireNonNull(regras, "As regras de alocação não podem ser nulas");
    }

    /**
     * Complexidade: O(n · (V + E) log V), com n bolsas no estoque, V locais e E conexões do grafo.
     * Consultar a frente da fila é O(1). O estoque é percorrido em ordem FEFO; para cada bolsa que
     * atende a requisição (compatibilidade O(1) pela matriz) roda-se o Dijkstra até o hospital,
     * O((V + E) log V), e a primeira com caminho vence. Confirmar custa O(n) para retirar a bolsa do
     * estoque, O(1) para desenfileirar e O(1) para registrar no histórico. Se nada for alocado, fila,
     * estoque e histórico ficam como estavam.
     */
    public Resultado<B, R> alocarProxima(FilaRequisicoes<R> fila, EstoqueIndexado<B> estoque,
                                         HistoricoOperacoes<B> historico) {
        Objects.requireNonNull(fila, "A fila não pode ser nula");
        Objects.requireNonNull(estoque, "O estoque não pode ser nulo");
        Objects.requireNonNull(historico, "O histórico não pode ser nulo");

        Optional<R> proxima = fila.frente();

        if (proxima.isEmpty()) {
            return Resultado.semAlocacao(Status.FILA_VAZIA);
        }

        R requisicao = proxima.get();
        String destino = regras.municipioDoHospital(requisicao);

        if (destino == null) {
            return Resultado.semAlocacao(Status.SEM_ROTA);
        }

        boolean encontrouCompativel = false;

        for (B bolsa : estoque.listar()) {
            if (!regras.podeAtender(bolsa, requisicao)) {
                continue;
            }

            encontrouCompativel = true;
            Optional<GrafoTransporte.Rota> rota = caminho(regras.municipioDaBolsa(bolsa), destino);

            if (rota.isEmpty()) {
                continue;
            }

            historico.registrar(Operacao.alocacao(bolsa, regras.idRequisicao(requisicao)));
            estoque.remover(regras.idBolsa(bolsa));
            fila.desenfileirar();

            return new Resultado<>(Status.OK, requisicao, bolsa, rota.get());
        }

        return Resultado.semAlocacao(encontrouCompativel ? Status.SEM_ROTA : Status.SEM_COMPATIVEL);
    }

    private Optional<GrafoTransporte.Rota> caminho(String origem, String destino) {
        if (origem == null) {
            return Optional.empty();
        }

        try {
            return grafo.calcularCaminhoMinimo(origem, destino);
        } catch (IllegalArgumentException localForaDoMapa) {
            return Optional.empty();
        }
    }
}