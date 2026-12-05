#ifndef ALOCACAO_H
#define ALOCACAO_H

#include <stddef.h>

#include "estoque.h"
#include "fila_requisicoes.h"
#include "grafo.h"
#include "historico.h"
#include "modelo.h"

typedef enum {
    ALOCACAO_OK,
    ALOCACAO_FILA_VAZIA,
    ALOCACAO_SEM_COMPATIVEL,
    ALOCACAO_SEM_ROTA,
    ALOCACAO_ERRO
} StatusAlocacao;

typedef struct {
    Requisicao requisicao;
    Bolsa bolsa;
    Caminho caminho;
} Alocacao;

StatusAlocacao alocarProximaRequisicao(FilaRequisicoes *fila, Estoque *estoque, Pilha *historico,
                                       const Grafo *grafo, const Instituicao *instituicoes,
                                       size_t quantidadeInstituicoes, Alocacao *saida);

void alocacao_liberar(Alocacao *alocacao);

#endif