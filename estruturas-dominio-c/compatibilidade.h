#ifndef COMPATIBILIDADE_H
#define COMPATIBILIDADE_H

#include <stdbool.h>

#include "modelo.h"

typedef enum { HEMACIAS, PLASMA, PLAQUETAS, CRIOPRECIPITADO } TipoHemocomponente;

extern const bool matrizCompatibilidade[4][8][8];

int componentePorNome(const char *nome);

bool ehCompativel(TipoHemocomponente componente, TipoABO aboDoador, FatorRh rhDoador,
                  TipoABO aboReceptor, FatorRh rhReceptor);

bool bolsaAtendeRequisicao(const Bolsa *bolsa, const Requisicao *requisicao);

#endif