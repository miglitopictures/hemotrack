#include <stdlib.h>

#include "fila_requisicoes.h"

void inicializarFila(FilaRequisicoes *fila) {
    if (fila == NULL) {
        return;
    }

    fila->inicio = NULL;
    fila->fim = NULL;
    fila->quantidade = 0;
}

bool enfileirarRequisicao(FilaRequisicoes *fila, Requisicao requisicao) {
    if (fila == NULL) {
        return false;
    }

    NoRequisicao *novoNo = malloc(sizeof(NoRequisicao));

    if (novoNo == NULL) {
        return false;
    }

    novoNo->dados = requisicao;
    novoNo->proximo = NULL;

    if (fila->fim == NULL) {
        fila->inicio = novoNo;
    } else {
        fila->fim->proximo = novoNo;
    }

    fila->fim = novoNo;
    fila->quantidade++;

    return true;
}

bool desenfileirarRequisicao(FilaRequisicoes *fila, Requisicao *resultado) {
    if (fila == NULL || resultado == NULL || fila->inicio == NULL) {
        return false;
    }

    NoRequisicao *removido = fila->inicio;
    *resultado = removido->dados;
    fila->inicio = removido->proximo;

    if (fila->inicio == NULL) {
        fila->fim = NULL;
    }

    free(removido);
    fila->quantidade--;

    return true;
}

bool frenteRequisicao(const FilaRequisicoes *fila, Requisicao *resultado) {
    (void) fila;
    (void) resultado;
    return false;
}

void liberarFila(FilaRequisicoes *fila) {
    if (fila == NULL) {
        return;
    }

    NoRequisicao *atual = fila->inicio;

    while (atual != NULL) {
        NoRequisicao *proximo = atual->proximo;
        free(atual);
        atual = proximo;
    }

    fila->inicio = NULL;
    fila->fim = NULL;
    fila->quantidade = 0;
}