#ifndef ROTA_H
#define ROTA_H

#include <stdbool.h>

#include "grafo.h"

typedef struct {
    int *ordem;
    int quantidade;
    int *caminho;
    int tamanhoCaminho;
    double distancia;
} Rota;

bool rota_vizinhoMaisProximo(const Grafo *grafo, const char *origem, const char **destinos, int quantidade,
                             Rota *saida);

void rota_liberar(Rota *rota);

#endif