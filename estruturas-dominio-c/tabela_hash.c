#include "tabela_hash.h"

bool hash_inicializar(TabelaHash *tabela, size_t capacidade) {
    (void) tabela;
    (void) capacidade;
    return false;
}

size_t hash_indice(const TabelaHash *tabela, long long chave) {
    (void) tabela;
    (void) chave;
    return 0;
}

bool hash_inserir(TabelaHash *tabela, long long chave, NoBolsa *no) {
    (void) tabela;
    (void) chave;
    (void) no;
    return false;
}

NoBolsa *hash_buscar(const TabelaHash *tabela, long long chave) {
    (void) tabela;
    (void) chave;
    return NULL;
}

bool hash_remover(TabelaHash *tabela, long long chave) {
    (void) tabela;
    (void) chave;
    return false;
}

void hash_liberar(TabelaHash *tabela) {
    (void) tabela;
}
