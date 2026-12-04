#include "alocacao.h"

StatusAlocacao alocarProximaRequisicao(FilaRequisicoes *fila, Estoque *estoque, Pilha *historico,
                                       const Grafo *grafo, const Instituicao *instituicoes,
                                       size_t quantidadeInstituicoes, Alocacao *saida) {
    (void) fila;
    (void) estoque;
    (void) historico;
    (void) grafo;
    (void) instituicoes;
    (void) quantidadeInstituicoes;
    (void) saida;
    return ALOCACAO_ERRO;
}

void alocacao_liberar(Alocacao *alocacao) {
    (void) alocacao;
}