package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.util.Objects;

import com.hemotrack.backend.estoque.negocio.aplicacao.EstoqueIndexado;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes;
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
        this.grafo = grafo;
        this.regras = regras;
    }

    public Resultado<B, R> alocarProxima(FilaRequisicoes<R> fila, EstoqueIndexado<B> estoque,
                                         HistoricoOperacoes<B> historico) {
        return Resultado.semAlocacao(Status.SEM_COMPATIVEL);
    }
}