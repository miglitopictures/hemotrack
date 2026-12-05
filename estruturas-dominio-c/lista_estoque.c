#include <stdlib.h>

#include "lista_estoque.h"

void inicializarLista(ListaEstoque *lista) {
    if (lista == NULL) {
        return;
    }

    lista->inicio = NULL;
    lista->quantidade = 0;
}

/* Complexidade: O(n), com n = quantidade de bolsas. O laço avança com anterior/atual até a primeira bolsa de validade maior; no pior caso (bolsa que vence por último) percorre a lista inteira, no melhor caso (lista vazia ou bolsa que vence antes de todas) para no primeiro nó. O encadeamento em si é O(1). */
bool inserirBolsaFEFO(ListaEstoque *lista, Bolsa bolsa) {
    if (lista == NULL || bolsa.validade_dias <= 0) {
        return false;
    }

    NoBolsa *novoNo = malloc(sizeof(NoBolsa));

    if (novoNo == NULL) {
        return false;
    }

    novoNo->dados = bolsa;

    NoBolsa *anterior = NULL;
    NoBolsa *atual = lista->inicio;

    while (atual != NULL && atual->dados.validade_dias <= bolsa.validade_dias) {
        anterior = atual;
        atual = atual->proximo;
    }

    novoNo->proximo = atual;

    if (anterior == NULL) {
        lista->inicio = novoNo;
    } else {
        anterior->proximo = novoNo;
    }

    lista->quantidade++;

    return true;
}

/* Complexidade: O(1). Como a lista está em ordem FEFO, a bolsa que vence primeiro é sempre o início; a função só desliga esse nó e o libera, sem percorrer a lista. */
bool removerPrimeiraBolsa(ListaEstoque *lista, Bolsa *resultado) {
    if (lista == NULL || resultado == NULL || lista->inicio == NULL) {
        return false;
    }

    NoBolsa *removido = lista->inicio;
    *resultado = removido->dados;
    lista->inicio = removido->proximo;

    free(removido);
    lista->quantidade--;

    return true;
}

bool buscarBolsaPorId(const ListaEstoque *lista, long long id, Bolsa *resultado) {
    if (lista == NULL || resultado == NULL) {
        return false;
    }

    NoBolsa *atual = lista->inicio;

    while (atual != NULL) {
        if (atual->dados.id == id) {
            *resultado = atual->dados;
            return true;
        }

        atual = atual->proximo;
    }

    return false;
}

bool removerBolsaPorId(ListaEstoque *lista, long long id) {
    if (lista == NULL) {
        return false;
    }

    NoBolsa *atual = lista->inicio;
    NoBolsa *anterior = NULL;

    while (atual != NULL) {
        if (atual->dados.id == id) {
            if (anterior == NULL) {
                lista->inicio = atual->proximo;
            } else {
                anterior->proximo = atual->proximo;
            }

            free(atual);
            lista->quantidade--;
            return true;
        }

        anterior = atual;
        atual = atual->proximo;
    }

    return false;
}

void liberarLista(ListaEstoque *lista) {
    if (lista == NULL) {
        return;
    }

    NoBolsa *atual = lista->inicio;

    while (atual != NULL) {
        NoBolsa *proximo = atual->proximo;
        free(atual);
        atual = proximo;
    }

    lista->inicio = NULL;
    lista->quantidade = 0;
}