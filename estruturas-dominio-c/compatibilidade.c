#include "compatibilidade.h"

const bool matrizCompatibilidade[4][8][8] = {{{0}}};

int componentePorNome(const char *nome) {
    (void) nome;
    return -1;
}

bool ehCompativel(TipoHemocomponente componente, TipoABO aboDoador, FatorRh rhDoador,
                  TipoABO aboReceptor, FatorRh rhReceptor) {
    (void) componente;
    (void) aboDoador;
    (void) rhDoador;
    (void) aboReceptor;
    (void) rhReceptor;
    return false;
}

bool bolsaAtendeRequisicao(const Bolsa *bolsa, const Requisicao *requisicao) {
    (void) bolsa;
    (void) requisicao;
    return false;
}