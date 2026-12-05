#ifndef GRAFO_H
#define GRAFO_H

#include <stdbool.h>

typedef struct Aresta {
    int destino;
    double peso;
    struct Aresta *proxima;
} Aresta;

typedef struct {
    char nome[64];
    Aresta *arestas;
} Vertice;

typedef struct {
    Vertice *vertices;
    int quantidade;
    int capacidade;
} Grafo;

typedef struct {
    int *locais;
    int quantidade;
    double distancia;
} Caminho;

bool grafo_inicializar(Grafo *grafo, int capacidade);

int grafo_adicionarLocal(Grafo *grafo, const char *nome);

int grafo_buscarLocal(const Grafo *grafo, const char *nome);

bool grafo_adicionarConexao(Grafo *grafo, const char *origem, const char *destino, double peso);

bool grafo_adicionarConexaoBidirecional(Grafo *grafo, const char *localA, const char *localB, double peso);

bool grafo_dijkstra(const Grafo *grafo, const char *origem, const char *destino, Caminho *saida);

void caminho_liberar(Caminho *caminho);

void grafo_liberar(Grafo *grafo);

#endif