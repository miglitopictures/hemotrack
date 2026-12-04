#include <stdlib.h>

#include "historico.h"

/* Complexidade: O(1). */
void pilha_inicializar(Pilha *pilha) {
    if (pilha == NULL) {
        return;
    }

    pilha->topo = NULL;
    pilha->quantidade = 0;
}

/* Complexidade: O(1). O novo nó entra no topo e aponta para o antigo topo. */
bool pilha_empilhar(Pilha *pilha, Operacao op) {
    if (pilha == NULL) {
        return false;
    }

    NoPilha *novo = malloc(sizeof(NoPilha));

    if (novo == NULL) {
        return false;
    }

    novo->op = op;
    novo->abaixo = pilha->topo;
    pilha->topo = novo;
    pilha->quantidade++;

    return true;
}

/* Complexidade: O(1). */
bool pilha_topo(const Pilha *pilha, Operacao *resultado) {
    if (pilha == NULL || resultado == NULL || pilha->topo == NULL) {
        return false;
    }

    *resultado = pilha->topo->op;

    return true;
}

/* Complexidade: O(1). */
bool pilha_desempilhar(Pilha *pilha, Operacao *resultado) {
    if (pilha == NULL || resultado == NULL || pilha->topo == NULL) {
        return false;
    }

    NoPilha *removido = pilha->topo;
    *resultado = removido->op;
    pilha->topo = removido->abaixo;
    pilha->quantidade--;
    free(removido);

    return true;
}

/* Complexidade: O(n), com n operações na pilha. */
void pilha_liberar(Pilha *pilha) {
    if (pilha == NULL) {
        return;
    }

    while (pilha->topo != NULL) {
        NoPilha *removido = pilha->topo;
        pilha->topo = removido->abaixo;
        free(removido);
    }

    pilha->quantidade = 0;
}

/* Complexidade: O(n), com n bolsas no estoque. Consultar o topo é O(1), mas desfazer uma entrada remove a bolsa do estoque e desfazer uma saída ou alocação a reinsere na posição FEFO; as duas operações do estoque são O(n). A operação só sai da pilha se o estoque aceitar a reversão. */
bool historico_desfazer(Pilha *pilha, Estoque *estoque) {
    Operacao op;

    if (estoque == NULL || !pilha_topo(pilha, &op)) {
        return false;
    }

    bool revertida;

    switch (op.tipo) {
        case OP_ENTRADA:
            revertida = estoque_remover(estoque, op.bolsa.id, NULL);
            break;
        case OP_SAIDA:
        case OP_ALOCACAO:
            revertida = estoque_inserir(estoque, op.bolsa);
            break;
        default:
            revertida = false;
            break;
    }

    if (!revertida) {
        return false;
    }

    return pilha_desempilhar(pilha, &op);
}