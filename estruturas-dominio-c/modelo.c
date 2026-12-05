#include "modelo.h"

/* Complexidade: O(1). Duas comparações e uma conta, sem laço; o custo é o mesmo para qualquer tipo. */
int indiceTipoSanguineo(TipoABO abo, FatorRh rh) {
    if (abo < ABO_A || abo > ABO_O || rh < RH_POSITIVO || rh > RH_NEGATIVO) {
        return -1;
    }

    return (int) abo * 2 + (int) rh;
}

/* Complexidade: O(n), com n = quantidade. Um único laço que, no pior caso (id inexistente ou na última posição), visita todas as instituições; no melhor caso o id está na primeira posição. */
const Instituicao *buscarInstituicao(const Instituicao *tabela, size_t quantidade, long long id) {
    if (tabela == NULL) {
        return NULL;
    }

    for (size_t i = 0; i < quantidade; i++) {
        if (tabela[i].id == id) {
            return &tabela[i];
        }
    }

    return NULL;
}