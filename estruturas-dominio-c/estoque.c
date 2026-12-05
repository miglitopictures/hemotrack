#include "estoque.h"

/* Complexidade: O(capacidade), o custo de inicializar a tabela hash. */
bool estoque_inicializar(Estoque *estoque, size_t capacidade) {
    if (estoque == NULL) {
        return false;
    }

    inicializarLista(&estoque->lista);

    return hash_inicializar(&estoque->indice, capacidade);
}

/* Complexidade: O(n). A checagem de id duplicado pelo hash é O(1) em média, mas a inserção FEFO na lista é O(n), e localizar o nó recém-inserido para guardá-lo no índice também percorre a lista. */
bool estoque_inserir(Estoque *estoque, Bolsa bolsa) {
    if (estoque == NULL || bolsa.validade_dias <= 0) {
        return false;
    }

    if (hash_buscar(&estoque->indice, bolsa.id) != NULL) {
        return false;
    }

    if (!inserirBolsaFEFO(&estoque->lista, bolsa)) {
        return false;
    }

    NoBolsa *no = estoque->lista.inicio;

    while (no != NULL && no->dados.id != bolsa.id) {
        no = no->proximo;
    }

    if (!hash_inserir(&estoque->indice, bolsa.id, no)) {
        removerBolsaPorId(&estoque->lista, bolsa.id);
        return false;
    }

    return true;
}

/* Complexidade: O(1) em média. Vai direto ao nó pelo índice hash, sem percorrer a lista. */
bool estoque_buscarPorId(const Estoque *estoque, long long id, Bolsa *resultado) {
    if (estoque == NULL || resultado == NULL) {
        return false;
    }

    NoBolsa *no = hash_buscar(&estoque->indice, id);

    if (no == NULL) {
        return false;
    }

    *resultado = no->dados;

    return true;
}

/* Complexidade: O(n). Descobrir se a bolsa existe é O(1) em média pelo hash, mas a lista é simplesmente encadeada: para desligar o nó é preciso achar o anterior, o que percorre a lista. */
bool estoque_remover(Estoque *estoque, long long id, Bolsa *resultado) {
    if (estoque == NULL) {
        return false;
    }

    NoBolsa *no = hash_buscar(&estoque->indice, id);

    if (no == NULL) {
        return false;
    }

    if (resultado != NULL) {
        *resultado = no->dados;
    }

    hash_remover(&estoque->indice, id);
    removerBolsaPorId(&estoque->lista, id);

    return true;
}

/* Complexidade: O(n + capacidade). Libera os nós da lista e os itens e baldes da tabela. */
void estoque_liberar(Estoque *estoque) {
    if (estoque == NULL) {
        return;
    }

    liberarLista(&estoque->lista);
    hash_liberar(&estoque->indice);
}