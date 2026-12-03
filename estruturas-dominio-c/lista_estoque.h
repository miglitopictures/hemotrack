#ifndef LISTA_ESTOQUE_H
#define LISTA_ESTOQUE_H

#include <stdbool.h>
#include <stddef.h>

#include "modelo.h"

typedef struct NoBolsa {
    Bolsa dados;
    struct NoBolsa *proximo;
} NoBolsa;

typedef struct {
    NoBolsa *inicio;
    size_t quantidade;
} ListaEstoque;

void inicializarLista(ListaEstoque *lista);

bool adicionarBolsa(ListaEstoque *lista, Bolsa bolsa);

bool inserirBolsaFEFO(ListaEstoque *lista, Bolsa bolsa);

bool removerPrimeiraBolsa(ListaEstoque *lista, Bolsa *resultado);

bool buscarBolsaPorId(const ListaEstoque *lista, long long id, Bolsa *resultado);

bool removerBolsaPorId(ListaEstoque *lista, long long id);

void liberarLista(ListaEstoque *lista);

#endif