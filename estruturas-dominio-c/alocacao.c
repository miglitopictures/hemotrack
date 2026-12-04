#include <string.h>

#include "alocacao.h"
#include "compatibilidade.h"

/*
 * Complexidade: O(m + n · (m + (V + E) log V)), com m instituições, n bolsas no estoque, V locais e
 * E conexões do grafo. Consultar a frente da fila é O(1) e localizar o hospital é O(m). A lista do
 * estoque é percorrida em ordem FEFO; para cada bolsa compatível (checagem O(1) pela matriz) busca-se a
 * instituição de origem, O(m), e roda-se o Dijkstra até o hospital, O((V + E) log V). A primeira bolsa
 * compatível com caminho vence. Confirmar a alocação custa O(n) para retirar a bolsa do estoque, O(1)
 * para desenfileirar e O(1) para empilhar no histórico. Se algo falhar antes da confirmação, fila,
 * estoque e histórico ficam como estavam.
 */
StatusAlocacao alocarProximaRequisicao(FilaRequisicoes *fila, Estoque *estoque, Pilha *historico,
                                       const Grafo *grafo, const Instituicao *instituicoes,
                                       size_t quantidadeInstituicoes, Alocacao *saida) {
    if (fila == NULL || estoque == NULL || historico == NULL || grafo == NULL || instituicoes == NULL ||
        saida == NULL) {
        return ALOCACAO_ERRO;
    }

    memset(saida, 0, sizeof(*saida));

    Requisicao requisicao;

    if (!frenteRequisicao(fila, &requisicao)) {
        return ALOCACAO_FILA_VAZIA;
    }

    const Instituicao *hospital = buscarInstituicao(instituicoes, quantidadeInstituicoes, requisicao.hospital_id);

    if (hospital == NULL) {
        return ALOCACAO_SEM_ROTA;
    }

    bool encontrouCompativel = false;

    for (NoBolsa *no = estoque->lista.inicio; no != NULL; no = no->proximo) {
        if (no->dados.em_transito || !bolsaAtendeRequisicao(&no->dados, &requisicao)) {
            continue;
        }

        encontrouCompativel = true;

        const Instituicao *origem =
            buscarInstituicao(instituicoes, quantidadeInstituicoes, no->dados.instituicao_atual_id);
        Caminho caminho = {0};

        if (origem == NULL || !grafo_dijkstra(grafo, origem->municipio, hospital->municipio, &caminho)) {
            continue;
        }

        Bolsa bolsa = no->dados;
        Operacao operacao = {.tipo = OP_ALOCACAO, .bolsa = bolsa, .requisicao_id = requisicao.id};

        if (!pilha_empilhar(historico, operacao)) {
            caminho_liberar(&caminho);
            return ALOCACAO_ERRO;
        }

        estoque_remover(estoque, bolsa.id, NULL);
        desenfileirarRequisicao(fila, &requisicao);

        saida->requisicao = requisicao;
        saida->bolsa = bolsa;
        saida->caminho = caminho;

        return ALOCACAO_OK;
    }

    return encontrouCompativel ? ALOCACAO_SEM_ROTA : ALOCACAO_SEM_COMPATIVEL;
}

/* Complexidade: O(1). Libera o caminho e zera a alocação. */
void alocacao_liberar(Alocacao *alocacao) {
    if (alocacao == NULL) {
        return;
    }

    caminho_liberar(&alocacao->caminho);
    memset(alocacao, 0, sizeof(*alocacao));
}