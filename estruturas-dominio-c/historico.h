#ifndef HISTORICO_H
#define HISTORICO_H

#include <stdbool.h>
#include <stddef.h>

#include "estoque.h"
#include "modelo.h"

typedef enum { OP_ENTRADA, OP_SAIDA, OP_ALOCACAO } TipoOperacao;

typedef struct {
    TipoOperacao tipo;
    Bolsa bolsa;
    long long requisicao_id;
} Operacao;

typedef struct NoPilha {
    Operacao op;
    struct NoPilha *abaixo;
} NoPilha;

typedef struct {
    NoPilha *topo;
    size_t quantidade;
} Pilha;

void pilha_inicializar(Pilha *pilha);

bool pilha_empilhar(Pilha *pilha, Operacao op);

bool pilha_topo(const Pilha *pilha, Operacao *resultado);

bool pilha_desempilhar(Pilha *pilha, Operacao *resultado);

void pilha_liberar(Pilha *pilha);

bool historico_desfazer(Pilha *pilha, Estoque *estoque);

#endif