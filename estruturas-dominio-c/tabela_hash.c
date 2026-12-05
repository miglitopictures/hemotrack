#include <stdlib.h>

#include "tabela_hash.h"

#define FATOR_DE_CARGA_MAXIMO 0.75

/* Função de hash: mistura os bits do id (multiplicação por uma constante ímpar grande e deslocamentos, como no finalizador do MurmurHash3) e reduz o resultado ao intervalo [0, capacidade) com o resto da divisão. A mistura espalha ids sequenciais (1, 2, 3...) por baldes distantes, evitando que caiam todos juntos. */
static size_t calcularIndice(long long chave, size_t capacidade) {
    unsigned long long x = (unsigned long long) chave;
    x ^= x >> 33;
    x *= 0xff51afd7ed558ccdULL;
    x ^= x >> 33;
    return (size_t) (x % capacidade);
}

/* Complexidade: O(capacidade). O calloc zera todos os baldes de uma vez. */
bool hash_inicializar(TabelaHash *tabela, size_t capacidade) {
    if (tabela == NULL || capacidade == 0) {
        return false;
    }

    tabela->baldes = calloc(capacidade, sizeof(NoHash *));

    if (tabela->baldes == NULL) {
        return false;
    }

    tabela->capacidade = capacidade;
    tabela->quantidade = 0;

    return true;
}

/* Complexidade: O(1). Só aplica a função de hash, sem percorrer nada. */
size_t hash_indice(const TabelaHash *tabela, long long chave) {
    return calcularIndice(chave, tabela->capacidade);
}

/* Complexidade: O(1) em média e O(n) no pior caso. Vai direto ao balde da chave e percorre só a lista de colisões daquele balde; com fator de carga até 0,75 e ids bem espalhados, essa lista tem em média menos de um item. O pior caso é todas as chaves caírem no mesmo balde. */
NoBolsa *hash_buscar(const TabelaHash *tabela, long long chave) {
    if (tabela == NULL || tabela->baldes == NULL) {
        return NULL;
    }

    NoHash *atual = tabela->baldes[hash_indice(tabela, chave)];

    while (atual != NULL) {
        if (atual->chave == chave) {
            return atual->no;
        }

        atual = atual->proximo;
    }

    return NULL;
}

/* Complexidade: O(n). Aloca o dobro de baldes e reposiciona cada item uma vez, reaproveitando os próprios nós (sem novo malloc por item). */
static bool redimensionar(TabelaHash *tabela) {
    size_t novaCapacidade = tabela->capacidade * 2;
    NoHash **novosBaldes = calloc(novaCapacidade, sizeof(NoHash *));

    if (novosBaldes == NULL) {
        return false;
    }

    for (size_t i = 0; i < tabela->capacidade; i++) {
        NoHash *atual = tabela->baldes[i];

        while (atual != NULL) {
            NoHash *proximo = atual->proximo;
            size_t destino = calcularIndice(atual->chave, novaCapacidade);
            atual->proximo = novosBaldes[destino];
            novosBaldes[destino] = atual;
            atual = proximo;
        }
    }

    free(tabela->baldes);
    tabela->baldes = novosBaldes;
    tabela->capacidade = novaCapacidade;

    return true;
}

/* Complexidade: O(1) amortizado e O(n) no pior caso. A verificação de duplicata e o encadeamento no início do balde custam O(1) em média. Quando o fator de carga passa de 0,75 a tabela dobra e reposiciona tudo em O(n); como isso só acontece depois de a quantidade dobrar, o custo dividido entre as inserções continua O(1). */
bool hash_inserir(TabelaHash *tabela, long long chave, NoBolsa *no) {
    if (tabela == NULL || tabela->baldes == NULL || no == NULL) {
        return false;
    }

    if (hash_buscar(tabela, chave) != NULL) {
        return false;
    }

    NoHash *novo = malloc(sizeof(NoHash));

    if (novo == NULL) {
        return false;
    }

    size_t indice = hash_indice(tabela, chave);
    novo->chave = chave;
    novo->no = no;
    novo->proximo = tabela->baldes[indice];
    tabela->baldes[indice] = novo;
    tabela->quantidade++;

    if ((double) tabela->quantidade / (double) tabela->capacidade > FATOR_DE_CARGA_MAXIMO) {
        redimensionar(tabela);
    }

    return true;
}

/* Complexidade: O(1) em média e O(n) no pior caso, pelo mesmo motivo da busca: só percorre a lista de colisões do balde da chave. */
bool hash_remover(TabelaHash *tabela, long long chave) {
    if (tabela == NULL || tabela->baldes == NULL) {
        return false;
    }

    size_t indice = hash_indice(tabela, chave);
    NoHash *anterior = NULL;
    NoHash *atual = tabela->baldes[indice];

    while (atual != NULL) {
        if (atual->chave == chave) {
            if (anterior == NULL) {
                tabela->baldes[indice] = atual->proximo;
            } else {
                anterior->proximo = atual->proximo;
            }

            free(atual);
            tabela->quantidade--;
            return true;
        }

        anterior = atual;
        atual = atual->proximo;
    }

    return false;
}

/* Complexidade: O(capacidade + n). Visita cada balde e libera cada item da tabela. Os nós da lista apontados pelos itens não são liberados aqui: quem é dono deles é a lista. */
void hash_liberar(TabelaHash *tabela) {
    if (tabela == NULL) {
        return;
    }

    if (tabela->baldes != NULL) {
        for (size_t i = 0; i < tabela->capacidade; i++) {
            NoHash *atual = tabela->baldes[i];

            while (atual != NULL) {
                NoHash *proximo = atual->proximo;
                free(atual);
                atual = proximo;
            }
        }
    }

    free(tabela->baldes);
    tabela->baldes = NULL;
    tabela->capacidade = 0;
    tabela->quantidade = 0;
}