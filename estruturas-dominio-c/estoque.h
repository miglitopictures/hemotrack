#ifndef ESTOQUE_H
#define ESTOQUE_H

#include <stdbool.h>
#include <stddef.h>

#include "lista_estoque.h"
#include "modelo.h"
#include "tabela_hash.h"

typedef struct {
    ListaEstoque lista;
    TabelaHash indice;
} Estoque;

bool estoque_inicializar(Estoque *estoque, size_t capacidade);

bool estoque_inserir(Estoque *estoque, Bolsa bolsa);

bool estoque_buscarPorId(const Estoque *estoque, long long id, Bolsa *resultado);

bool estoque_remover(Estoque *estoque, long long id, Bolsa *resultado);

void estoque_liberar(Estoque *estoque);

#endif
