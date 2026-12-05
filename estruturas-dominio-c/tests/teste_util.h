#ifndef TESTE_UTIL_H
#define TESTE_UTIL_H

#include <math.h>
#include <stdio.h>
#include <string.h>

#include "modelo.h"

static int testes_executados = 0;
static int testes_falhos = 0;
static int falhou_teste_atual = 0;

#define VERIFICAR(condicao)                                              \
    do {                                                                 \
        if (!(condicao)) {                                               \
            printf("    FALHOU: %s (linha %d)\n", #condicao, __LINE__); \
            falhou_teste_atual = 1;                                      \
        }                                                                \
    } while (0)

#define VERIFICAR_DOUBLE(obtido, esperado) VERIFICAR(fabs((obtido) - (esperado)) < 1e-9)

#define EXECUTAR(teste)                              \
    do {                                             \
        falhou_teste_atual = 0;                      \
        testes_executados++;                         \
        teste();                                     \
        if (falhou_teste_atual) {                    \
            testes_falhos++;                         \
            printf("[FALHA] %s\n", #teste);          \
        } else {                                     \
            printf("[ OK  ] %s\n", #teste);          \
        }                                            \
    } while (0)

#define FINALIZAR()                                                        \
    (printf("\n%d testes executados, %d falharam.\n", testes_executados,  \
            testes_falhos),                                                \
     testes_falhos == 0 ? 0 : 1)

static inline Bolsa criarBolsaCompleta(long long id, int validade, TipoABO abo, FatorRh rh,
                                       const char *componente, long long instituicao) {
    Bolsa bolsa = {0};
    bolsa.id = id;
    bolsa.instituicao_atual_id = instituicao;
    strncpy(bolsa.tipo_componente, componente, sizeof(bolsa.tipo_componente) - 1);
    bolsa.volume_ml = 450.0;
    bolsa.validade_dias = validade;
    bolsa.em_transito = false;
    bolsa.abo = abo;
    bolsa.rh = rh;
    return bolsa;
}

static inline Bolsa criarBolsa(long long id, int validade) {
    return criarBolsaCompleta(id, validade, ABO_A, RH_POSITIVO, "HEMACIAS", 1);
}

static inline Requisicao criarRequisicaoCompleta(long long id, long long hospital, TipoABO abo,
                                                 FatorRh rh, const char *componente) {
    Requisicao req = {0};
    req.id = id;
    req.hospital_id = hospital;
    strncpy(req.tipo_componente, componente, sizeof(req.tipo_componente) - 1);
    req.volume_ml = 450.0;
    req.abo = abo;
    req.rh = rh;
    return req;
}

static inline Requisicao criarRequisicao(long long id, long long hospital) {
    return criarRequisicaoCompleta(id, hospital, ABO_A, RH_POSITIVO, "HEMACIAS");
}

static inline void definirInstituicao(Instituicao *inst, long long id, const char *municipio) {
    memset(inst, 0, sizeof(*inst));
    inst->id = id;
    strncpy(inst->municipio, municipio, sizeof(inst->municipio) - 1);
}

#endif
