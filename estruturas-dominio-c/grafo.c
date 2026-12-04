#include <stddef.h>

#include "grafo.h"

bool grafo_inicializar(Grafo *grafo, int capacidade) {
    (void) grafo;
    (void) capacidade;
    return false;
}

int grafo_adicionarLocal(Grafo *grafo, const char *nome) {
    (void) grafo;
    (void) nome;
    return -1;
}

int grafo_buscarLocal(const Grafo *grafo, const char *nome) {
    (void) grafo;
    (void) nome;
    return -1;
}

bool grafo_adicionarConexao(Grafo *grafo, const char *origem, const char *destino, double peso) {
    (void) grafo;
    (void) origem;
    (void) destino;
    (void) peso;
    return false;
}

bool grafo_adicionarConexaoBidirecional(Grafo *grafo, const char *localA, const char *localB, double peso) {
    (void) grafo;
    (void) localA;
    (void) localB;
    (void) peso;
    return false;
}

bool grafo_dijkstra(const Grafo *grafo, const char *origem, const char *destino, Caminho *saida) {
    (void) grafo;
    (void) origem;
    (void) destino;
    (void) saida;
    return false;
}

void caminho_liberar(Caminho *caminho) {
    (void) caminho;
}

void grafo_liberar(Grafo *grafo) {
    (void) grafo;
}