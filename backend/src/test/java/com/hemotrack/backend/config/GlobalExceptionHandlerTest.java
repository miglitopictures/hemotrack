package com.hemotrack.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoProcessavelException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;

// Teste de unidade, sem Spring: cada excecao de dominio vira o status HTTP certo
// e mantem no "detail" a mesma mensagem de antes (e o texto que o front mostra ao usuario).
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void requisicaoNaoEncontrada_vira404ComAMesmaMensagem() {
        ProblemDetail problema = handler.tratarNaoEncontrado(NaoEncontradoException.requisicao());

        assertThat(problema.getStatus()).isEqualTo(404);
        assertThat(problema.getDetail()).isEqualTo("Requisição não encontrada");
    }

    @Test
    void transicaoInvalida_vira409ComAMensagemDoStatus() {
        ProblemDetail problema = handler.tratarConflito(
            ConflitoException.transicaoInvalida("Requisição não está aberta"));

        assertThat(problema.getStatus()).isEqualTo(409);
        assertThat(problema.getDetail()).isEqualTo("Requisição não está aberta");
        assertThat(problema.getType().toString()).endsWith("/transicao-invalida");
    }

    @Test
    void regraViolada_vira400ComAMensagemDaRegra() {
        ProblemDetail problema = handler.tratarRegraViolada(RegraVioladaException.volumeInvalido());

        assertThat(problema.getStatus()).isEqualTo(400);
        assertThat(problema.getDetail()).isEqualTo("Volume da requisição deve ser maior que zero");
        assertThat(problema.getType().toString()).endsWith("/volume-invalido");
    }

    @Test
    void semRota_vira422ComOrigemEDestino() {
        ProblemDetail problema = handler.tratarNaoProcessavel(
            NaoProcessavelException.semRota("Recife", "Manaus"));

        assertThat(problema.getStatus()).isEqualTo(422);
        assertThat(problema.getDetail()).isEqualTo("Não existe rota entre Recife e Manaus");
    }
}