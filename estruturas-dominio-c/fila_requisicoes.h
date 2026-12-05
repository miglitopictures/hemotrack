#ifndef FILA_REQUISICOES_H
#define FILA_REQUISICOES_H

#include <stdbool.h>
#include <stddef.h>

#include "modelo.h"

typedef struct NoRequisicao {
    Requisicao dados;
    struct NoRequisicao *proximo;
} NoRequisicao;

typedef struct {
    NoRequisicao *inicio;
    NoRequisicao *fim;
    size_t quantidade;
} FilaRequisicoes;

void inicializarFila(FilaRequisicoes *fila);

bool enfileirarRequisicao(FilaRequisicoes *fila, Requisicao requisicao);

bool desenfileirarRequisicao(FilaRequisicoes *fila, Requisicao *resultado);

bool frenteRequisicao(const FilaRequisicoes *fila, Requisicao *resultado);

void liberarFila(FilaRequisicoes *fila);

#endif