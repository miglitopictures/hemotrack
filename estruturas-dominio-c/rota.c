#include <stdlib.h>

#include "rota.h"

static bool acrescentarTrecho(Rota *rota, const Caminho *trecho) {
    int novoTamanho = rota->tamanhoCaminho + trecho->quantidade - 1;
    int *novoCaminho = realloc(rota->caminho, (size_t) novoTamanho * sizeof(int));

    if (novoCaminho == NULL) {
        return false;
    }

    rota->caminho = novoCaminho;

    for (int i = 1; i < trecho->quantidade; i++) {
        rota->caminho[rota->tamanhoCaminho++] = trecho->locais[i];
    }

    rota->distancia += trecho->distancia;

    return true;
}

/* Complexidade: O(n² · (V + E) log V), com n destinos, V locais e E conexões. A heurística dá n passos; em cada passo calcula o caminho mínimo (Dijkstra, O((V + E) log V)) do ponto atual até cada destino ainda não visitado, no total n + (n - 1) + ... + 1 = n(n + 1)/2 chamadas ao Dijkstra. Escolher sempre o mais próximo é uma decisão gulosa: a ordem final é boa, mas não é garantidamente a de menor distância total. Em caso de empate, vence o destino que aparece primeiro na lista. */
bool rota_vizinhoMaisProximo(const Grafo *grafo, const char *origem, const char **destinos, int quantidade,
                             Rota *saida) {
    if (grafo == NULL || origem == NULL || destinos == NULL || quantidade <= 0 || saida == NULL) {
        return false;
    }

    int atual = grafo_buscarLocal(grafo, origem);

    if (atual < 0) {
        return false;
    }

    int *indices = malloc((size_t) quantidade * sizeof(int));
    bool *visitados = calloc((size_t) quantidade, sizeof(bool));
    Rota rota = {0};
    rota.ordem = malloc((size_t) quantidade * sizeof(int));
    rota.caminho = malloc(sizeof(int));
    bool ok = indices != NULL && visitados != NULL && rota.ordem != NULL && rota.caminho != NULL;

    for (int i = 0; ok && i < quantidade; i++) {
        indices[i] = grafo_buscarLocal(grafo, destinos[i]);

        if (indices[i] < 0) {
            ok = false;
        }
    }

    if (ok) {
        rota.caminho[0] = atual;
        rota.tamanhoCaminho = 1;
    }

    for (int passo = 0; ok && passo < quantidade; passo++) {
        int escolhido = -1;
        Caminho melhor = {0};

        for (int i = 0; i < quantidade; i++) {
            if (visitados[i]) {
                continue;
            }

            Caminho trecho = {0};

            if (!grafo_dijkstra(grafo, grafo->vertices[atual].nome, destinos[i], &trecho)) {
                continue;
            }

            if (escolhido < 0 || trecho.distancia < melhor.distancia) {
                caminho_liberar(&melhor);
                melhor = trecho;
                escolhido = i;
            } else {
                caminho_liberar(&trecho);
            }
        }

        if (escolhido < 0) {
            ok = false;
            break;
        }

        visitados[escolhido] = true;
        rota.ordem[rota.quantidade++] = indices[escolhido];
        ok = acrescentarTrecho(&rota, &melhor);
        atual = indices[escolhido];
        caminho_liberar(&melhor);
    }

    free(indices);
    free(visitados);

    if (!ok) {
        rota_liberar(&rota);
        return false;
    }

    *saida = rota;

    return true;
}

/* Complexidade: O(1). Libera os dois vetores da rota. */
void rota_liberar(Rota *rota) {
    if (rota == NULL) {
        return;
    }

    free(rota->ordem);
    free(rota->caminho);
    rota->ordem = NULL;
    rota->caminho = NULL;
    rota->quantidade = 0;
    rota->tamanhoCaminho = 0;
    rota->distancia = 0;
}