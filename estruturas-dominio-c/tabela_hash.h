#ifndef TABELA_HASH_H
#define TABELA_HASH_H

#include <stdbool.h>
#include <stddef.h>

#include "lista_estoque.h"

typedef struct NoHash {
    long long chave;
    NoBolsa *no;
    struct NoHash *proximo;
} NoHash;

typedef struct {
    NoHash **baldes;
    size_t capacidade;
    size_t quantidade;
} TabelaHash;

bool hash_inicializar(TabelaHash *tabela, size_t capacidade);

size_t hash_indice(const TabelaHash *tabela, long long chave);

bool hash_inserir(TabelaHash *tabela, long long chave, NoBolsa *no);

NoBolsa *hash_buscar(const TabelaHash *tabela, long long chave);

bool hash_remover(TabelaHash *tabela, long long chave);

void hash_liberar(TabelaHash *tabela);

#endif
