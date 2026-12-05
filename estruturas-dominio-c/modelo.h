#ifndef MODELO_H
#define MODELO_H

#include <stdbool.h>
#include <stddef.h>

typedef enum { ABO_A, ABO_B, ABO_AB, ABO_O } TipoABO;

typedef enum { RH_POSITIVO, RH_NEGATIVO } FatorRh;

typedef struct {
    long long id;
    long long instituicao_atual_id;
    char tipo_componente[32];
    double volume_ml;
    int validade_dias;
    bool em_transito;
    TipoABO abo;
    FatorRh rh;
} Bolsa;

typedef struct {
    long long id;
    long long hospital_id;
    char tipo_componente[32];
    double volume_ml;
    TipoABO abo;
    FatorRh rh;
} Requisicao;

typedef struct {
    long long id;
    char municipio[64];
} Instituicao;

int indiceTipoSanguineo(TipoABO abo, FatorRh rh);

const Instituicao *buscarInstituicao(const Instituicao *tabela, size_t quantidade, long long id);

#endif
