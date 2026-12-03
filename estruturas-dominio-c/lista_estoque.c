#include <stdlib.h>

#include "lista_estoque.h"

void inicializarLista(ListaEstoque *lista) {
    if (lista == NULL) {
        return;
    }

    lista->inicio = NULL;
    lista->quantidade = 0;
}

bool adicionarBolsa(ListaEstoque *lista, Bolsa bolsa) {
    if (lista == NULL) {
        return false;
    }

    NoBolsa *novoNo = malloc(sizeof(NoBolsa));

    if (novoNo == NULL) {
        return false;
    }

    novoNo->dados = bolsa;
    novoNo->proximo = lista->inicio;
    lista->inicio = novoNo;
    lista->quantidade++;

    return true;
}

bool inserirBolsaFEFO(ListaEstoque *lista, Bolsa bolsa) {
    (void) lista;
    (void) bolsa;
    return false;
}

bool removerPrimeiraBolsa(ListaEstoque *lista, Bolsa *resultado) {
    (void) lista;
    (void) resultado;
    return false;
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