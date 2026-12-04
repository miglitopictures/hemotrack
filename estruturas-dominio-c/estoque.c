#include "estoque.h"

bool estoque_inicializar(Estoque *estoque, size_t capacidade) {
    (void) estoque;
    (void) capacidade;
    return false;
}

bool estoque_inserir(Estoque *estoque, Bolsa bolsa) {
    (void) estoque;
    (void) bolsa;
    return false;
}

bool estoque_buscarPorId(const Estoque *estoque, long long id, Bolsa *resultado) {
    (void) estoque;
    (void) id;
    (void) resultado;
    return false;
}

bool estoque_remover(Estoque *estoque, long long id, Bolsa *resultado) {
    (void) estoque;
    (void) id;
    (void) resultado;
    return false;
}

void estoque_liberar(Estoque *estoque) {
    (void) estoque;
}
