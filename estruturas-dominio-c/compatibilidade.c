#include <string.h>

#include "compatibilidade.h"

/* Matriz de compatibilidade [componente][doador][receptor]. As linhas e colunas seguem o índice de indiceTipoSanguineo: A+, A-, B+, B-, AB+, AB-, O+, O-. Hemácias: O doa para todos e AB recebe de todos, e Rh positivo só doa para Rh positivo. Plasma e crioprecipitado: o inverso no ABO (AB doa para todos e O recebe de todos) e o Rh não conta. Plaquetas: ABO do plasma e Rh das hemácias. */
const bool matrizCompatibilidade[4][8][8] = {
    [HEMACIAS] = {
        {1, 0, 0, 0, 1, 0, 0, 0},
        {1, 1, 0, 0, 1, 1, 0, 0},
        {0, 0, 1, 0, 1, 0, 0, 0},
        {0, 0, 1, 1, 1, 1, 0, 0},
        {0, 0, 0, 0, 1, 0, 0, 0},
        {0, 0, 0, 0, 1, 1, 0, 0},
        {1, 0, 1, 0, 1, 0, 1, 0},
        {1, 1, 1, 1, 1, 1, 1, 1},
    },
    [PLASMA] = {
        {1, 1, 0, 0, 0, 0, 1, 1},
        {1, 1, 0, 0, 0, 0, 1, 1},
        {0, 0, 1, 1, 0, 0, 1, 1},
        {0, 0, 1, 1, 0, 0, 1, 1},
        {1, 1, 1, 1, 1, 1, 1, 1},
        {1, 1, 1, 1, 1, 1, 1, 1},
        {0, 0, 0, 0, 0, 0, 1, 1},
        {0, 0, 0, 0, 0, 0, 1, 1},
    },
    [PLAQUETAS] = {
        {1, 0, 0, 0, 0, 0, 1, 0},
        {1, 1, 0, 0, 0, 0, 1, 1},
        {0, 0, 1, 0, 0, 0, 1, 0},
        {0, 0, 1, 1, 0, 0, 1, 1},
        {1, 0, 1, 0, 1, 0, 1, 0},
        {1, 1, 1, 1, 1, 1, 1, 1},
        {0, 0, 0, 0, 0, 0, 1, 0},
        {0, 0, 0, 0, 0, 0, 1, 1},
    },
    [CRIOPRECIPITADO] = {
        {1, 1, 0, 0, 0, 0, 1, 1},
        {1, 1, 0, 0, 0, 0, 1, 1},
        {0, 0, 1, 1, 0, 0, 1, 1},
        {0, 0, 1, 1, 0, 0, 1, 1},
        {1, 1, 1, 1, 1, 1, 1, 1},
        {1, 1, 1, 1, 1, 1, 1, 1},
        {0, 0, 0, 0, 0, 0, 1, 1},
        {0, 0, 0, 0, 0, 0, 1, 1},
    },
};

static const char *const NOMES_COMPONENTES[4] = {
    [HEMACIAS] = "HEMACIAS",
    [PLASMA] = "PLASMA",
    [PLAQUETAS] = "PLAQUETAS",
    [CRIOPRECIPITADO] = "CRIOPRECIPITADO",
};

/* Complexidade: O(1). Compara o nome com os 4 componentes conhecidos, um número fixo de comparações que não depende do estoque. */
int componentePorNome(const char *nome) {
    if (nome == NULL) {
        return -1;
    }

    for (int i = 0; i < 4; i++) {
        if (strcmp(nome, NOMES_COMPONENTES[i]) == 0) {
            return i;
        }
    }

    return -1;
}

/* Complexidade: O(1). Calcula os dois índices e lê uma posição da matriz, sem laço; o custo é o mesmo para qualquer tipo e qualquer tamanho de estoque. */
bool ehCompativel(TipoHemocomponente componente, TipoABO aboDoador, FatorRh rhDoador,
                  TipoABO aboReceptor, FatorRh rhReceptor) {
    if (componente < HEMACIAS || componente > CRIOPRECIPITADO) {
        return false;
    }

    int doador = indiceTipoSanguineo(aboDoador, rhDoador);
    int receptor = indiceTipoSanguineo(aboReceptor, rhReceptor);

    if (doador < 0 || receptor < 0) {
        return false;
    }

    return matrizCompatibilidade[componente][doador][receptor];
}

/* Complexidade: O(1). Uma comparação de nomes de componente, uma busca entre os 4 componentes e uma consulta à matriz. */
bool bolsaAtendeRequisicao(const Bolsa *bolsa, const Requisicao *requisicao) {
    if (bolsa == NULL || requisicao == NULL) {
        return false;
    }

    if (strcmp(bolsa->tipo_componente, requisicao->tipo_componente) != 0) {
        return false;
    }

    int componente = componentePorNome(bolsa->tipo_componente);

    if (componente < 0) {
        return false;
    }

    return ehCompativel((TipoHemocomponente) componente, bolsa->abo, bolsa->rh, requisicao->abo, requisicao->rh);
}