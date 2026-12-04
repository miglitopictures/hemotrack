#include <math.h>
#include <stdlib.h>
#include <string.h>

#include "grafo.h"

typedef struct {
    int local;
    double distancia;
} EntradaFila;

typedef struct {
    EntradaFila *itens;
    int quantidade;
    int capacidade;
} FilaPrioridade;

/* Complexidade: O(capacidade). Aloca o vetor de vértices de uma vez. */
bool grafo_inicializar(Grafo *grafo, int capacidade) {
    if (grafo == NULL || capacidade <= 0) {
        return false;
    }

    grafo->vertices = calloc((size_t) capacidade, sizeof(Vertice));

    if (grafo->vertices == NULL) {
        return false;
    }

    grafo->quantidade = 0;
    grafo->capacidade = capacidade;

    return true;
}

/* Complexidade: O(V), com V = quantidade de locais. Compara o nome com cada local cadastrado. */
int grafo_buscarLocal(const Grafo *grafo, const char *nome) {
    if (grafo == NULL || nome == NULL) {
        return -1;
    }

    for (int i = 0; i < grafo->quantidade; i++) {
        if (strcmp(grafo->vertices[i].nome, nome) == 0) {
            return i;
        }
    }

    return -1;
}

/* Complexidade: O(V) amortizado. A busca por nome repetido percorre os locais; quando o vetor enche, o realloc dobra a capacidade, o que dividido entre as inserções continua O(1). */
int grafo_adicionarLocal(Grafo *grafo, const char *nome) {
    if (grafo == NULL || nome == NULL || nome[0] == '\0' || grafo->vertices == NULL) {
        return -1;
    }

    int existente = grafo_buscarLocal(grafo, nome);

    if (existente >= 0) {
        return existente;
    }

    if (grafo->quantidade == grafo->capacidade) {
        int novaCapacidade = grafo->capacidade * 2;
        Vertice *novos = realloc(grafo->vertices, (size_t) novaCapacidade * sizeof(Vertice));

        if (novos == NULL) {
            return -1;
        }

        grafo->vertices = novos;
        grafo->capacidade = novaCapacidade;
    }

    Vertice *vertice = &grafo->vertices[grafo->quantidade];
    memset(vertice, 0, sizeof(Vertice));
    strncpy(vertice->nome, nome, sizeof(vertice->nome) - 1);

    return grafo->quantidade++;
}

static bool pesoValido(double peso) {
    return isfinite(peso) && peso >= 0;
}

/* Complexidade: O(V). Localiza ou registra os dois locais; encadear a aresta no início da lista de adjacência é O(1). */
bool grafo_adicionarConexao(Grafo *grafo, const char *origem, const char *destino, double peso) {
    if (grafo == NULL || !pesoValido(peso)) {
        return false;
    }

    if (origem == NULL || origem[0] == '\0' || destino == NULL || destino[0] == '\0') {
        return false;
    }

    int indiceOrigem = grafo_adicionarLocal(grafo, origem);
    int indiceDestino = grafo_adicionarLocal(grafo, destino);

    if (indiceOrigem < 0 || indiceDestino < 0) {
        return false;
    }

    Aresta *aresta = malloc(sizeof(Aresta));

    if (aresta == NULL) {
        return false;
    }

    aresta->destino = indiceDestino;
    aresta->peso = peso;
    aresta->proxima = grafo->vertices[indiceOrigem].arestas;
    grafo->vertices[indiceOrigem].arestas = aresta;

    return true;
}

/* Complexidade: O(V), duas chamadas a grafo_adicionarConexao. */
bool grafo_adicionarConexaoBidirecional(Grafo *grafo, const char *localA, const char *localB, double peso) {
    if (grafo == NULL || !pesoValido(peso)) {
        return false;
    }

    return grafo_adicionarConexao(grafo, localA, localB, peso) &&
           grafo_adicionarConexao(grafo, localB, localA, peso);
}

static bool fila_inserir(FilaPrioridade *fila, int local, double distancia) {
    if (fila->quantidade == fila->capacidade) {
        int novaCapacidade = fila->capacidade * 2;
        EntradaFila *novos = realloc(fila->itens, (size_t) novaCapacidade * sizeof(EntradaFila));

        if (novos == NULL) {
            return false;
        }

        fila->itens = novos;
        fila->capacidade = novaCapacidade;
    }

    int i = fila->quantidade++;
    fila->itens[i].local = local;
    fila->itens[i].distancia = distancia;

    while (i > 0) {
        int pai = (i - 1) / 2;

        if (fila->itens[pai].distancia <= fila->itens[i].distancia) {
            break;
        }

        EntradaFila troca = fila->itens[pai];
        fila->itens[pai] = fila->itens[i];
        fila->itens[i] = troca;
        i = pai;
    }

    return true;
}

static EntradaFila fila_removerMenor(FilaPrioridade *fila) {
    EntradaFila menor = fila->itens[0];
    fila->itens[0] = fila->itens[--fila->quantidade];

    int i = 0;

    while (true) {
        int esquerda = 2 * i + 1;
        int direita = 2 * i + 2;
        int escolhido = i;

        if (esquerda < fila->quantidade && fila->itens[esquerda].distancia < fila->itens[escolhido].distancia) {
            escolhido = esquerda;
        }

        if (direita < fila->quantidade && fila->itens[direita].distancia < fila->itens[escolhido].distancia) {
            escolhido = direita;
        }

        if (escolhido == i) {
            break;
        }

        EntradaFila troca = fila->itens[escolhido];
        fila->itens[escolhido] = fila->itens[i];
        fila->itens[i] = troca;
        i = escolhido;
    }

    return menor;
}

/* Complexidade: O((V + E) log V), com V locais e E conexões. A fila de prioridade é um heap binário: cada inserção e cada remoção do menor custam O(log V) (no máximo uma inserção por relaxamento de aresta, e entradas antigas são descartadas ao sair da fila, como na PriorityQueue da versão Java). Cada aresta é examinada uma vez, quando seu local de origem sai da fila. A reconstrução do caminho é O(V). */
bool grafo_dijkstra(const Grafo *grafo, const char *origem, const char *destino, Caminho *saida) {
    if (grafo == NULL || saida == NULL) {
        return false;
    }

    int indiceOrigem = grafo_buscarLocal(grafo, origem);
    int indiceDestino = grafo_buscarLocal(grafo, destino);

    if (indiceOrigem < 0 || indiceDestino < 0) {
        return false;
    }

    int n = grafo->quantidade;
    double *distancias = malloc((size_t) n * sizeof(double));
    int *anteriores = malloc((size_t) n * sizeof(int));
    FilaPrioridade fila = {malloc(16 * sizeof(EntradaFila)), 0, 16};
    bool encontrado = false;

    if (distancias == NULL || anteriores == NULL || fila.itens == NULL) {
        free(distancias);
        free(anteriores);
        free(fila.itens);
        return false;
    }

    for (int i = 0; i < n; i++) {
        distancias[i] = INFINITY;
        anteriores[i] = -1;
    }

    distancias[indiceOrigem] = 0;
    bool semMemoria = !fila_inserir(&fila, indiceOrigem, 0);

    while (!semMemoria && fila.quantidade > 0) {
        EntradaFila atual = fila_removerMenor(&fila);

        if (atual.distancia > distancias[atual.local]) {
            continue;
        }

        if (atual.local == indiceDestino) {
            break;
        }

        for (Aresta *aresta = grafo->vertices[atual.local].arestas; aresta != NULL; aresta = aresta->proxima) {
            double novaDistancia = atual.distancia + aresta->peso;

            if (novaDistancia < distancias[aresta->destino]) {
                distancias[aresta->destino] = novaDistancia;
                anteriores[aresta->destino] = atual.local;

                if (!fila_inserir(&fila, aresta->destino, novaDistancia)) {
                    semMemoria = true;
                    break;
                }
            }
        }
    }

    if (!semMemoria && isfinite(distancias[indiceDestino])) {
        int tamanho = 0;

        for (int local = indiceDestino; local != -1; local = anteriores[local]) {
            tamanho++;
        }

        int *locais = malloc((size_t) tamanho * sizeof(int));

        if (locais != NULL) {
            int posicao = tamanho;

            for (int local = indiceDestino; local != -1; local = anteriores[local]) {
                locais[--posicao] = local;
            }

            saida->locais = locais;
            saida->quantidade = tamanho;
            saida->distancia = distancias[indiceDestino];
            encontrado = true;
        }
    }

    free(distancias);
    free(anteriores);
    free(fila.itens);

    return encontrado;
}

/* Complexidade: O(1). Libera o vetor de locais do caminho. */
void caminho_liberar(Caminho *caminho) {
    if (caminho == NULL) {
        return;
    }

    free(caminho->locais);
    caminho->locais = NULL;
    caminho->quantidade = 0;
    caminho->distancia = 0;
}

/* Complexidade: O(V + E). Libera cada aresta de cada lista de adjacência e depois o vetor de vértices. */
void grafo_liberar(Grafo *grafo) {
    if (grafo == NULL) {
        return;
    }

    for (int i = 0; i < grafo->quantidade; i++) {
        Aresta *atual = grafo->vertices[i].arestas;

        while (atual != NULL) {
            Aresta *proxima = atual->proxima;
            free(atual);
            atual = proxima;
        }
    }

    free(grafo->vertices);
    grafo->vertices = NULL;
    grafo->quantidade = 0;
    grafo->capacidade = 0;
}