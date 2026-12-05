#include "teste_util.h"
#include "compatibilidade.h"

typedef struct {
    TipoABO abo;
    FatorRh rh;
    const char *nome;
} TipoTeste;

static const TipoTeste TIPOS[8] = {
    {ABO_A, RH_POSITIVO, "A+"},   {ABO_A, RH_NEGATIVO, "A-"},
    {ABO_B, RH_POSITIVO, "B+"},   {ABO_B, RH_NEGATIVO, "B-"},
    {ABO_AB, RH_POSITIVO, "AB+"}, {ABO_AB, RH_NEGATIVO, "AB-"},
    {ABO_O, RH_POSITIVO, "O+"},   {ABO_O, RH_NEGATIVO, "O-"},
};

static const bool ESPERADO_HEMACIAS[8][8] = {
    {1, 0, 0, 0, 1, 0, 0, 0},
    {1, 1, 0, 0, 1, 1, 0, 0},
    {0, 0, 1, 0, 1, 0, 0, 0},
    {0, 0, 1, 1, 1, 1, 0, 0},
    {0, 0, 0, 0, 1, 0, 0, 0},
    {0, 0, 0, 0, 1, 1, 0, 0},
    {1, 0, 1, 0, 1, 0, 1, 0},
    {1, 1, 1, 1, 1, 1, 1, 1},
};

static const bool ESPERADO_PLAQUETAS[8][8] = {
    {1, 0, 0, 0, 0, 0, 1, 0},
    {1, 1, 0, 0, 0, 0, 1, 1},
    {0, 0, 1, 0, 0, 0, 1, 0},
    {0, 0, 1, 1, 0, 0, 1, 1},
    {1, 0, 1, 0, 1, 0, 1, 0},
    {1, 1, 1, 1, 1, 1, 1, 1},
    {0, 0, 0, 0, 0, 0, 1, 0},
    {0, 0, 0, 0, 0, 0, 1, 1},
};

static const bool ESPERADO_PLASMA[8][8] = {
    {1, 1, 0, 0, 0, 0, 1, 1},
    {1, 1, 0, 0, 0, 0, 1, 1},
    {0, 0, 1, 1, 0, 0, 1, 1},
    {0, 0, 1, 1, 0, 0, 1, 1},
    {1, 1, 1, 1, 1, 1, 1, 1},
    {1, 1, 1, 1, 1, 1, 1, 1},
    {0, 0, 0, 0, 0, 0, 1, 1},
    {0, 0, 0, 0, 0, 0, 1, 1},
};

static void verificarTabela(TipoHemocomponente componente, const bool esperado[8][8], const char *nome) {
    for (int d = 0; d < 8; d++) {
        for (int r = 0; r < 8; r++) {
            bool obtido = ehCompativel(componente, TIPOS[d].abo, TIPOS[d].rh, TIPOS[r].abo, TIPOS[r].rh);
            if (obtido != esperado[d][r]) {
                printf("    %s: doador %s -> receptor %s esperado %d\n", nome, TIPOS[d].nome, TIPOS[r].nome,
                       esperado[d][r]);
                falhou_teste_atual = 1;
            }
        }
    }
}

static void verificarMatriz(TipoHemocomponente componente, const bool esperado[8][8]) {
    for (int d = 0; d < 8; d++) {
        for (int r = 0; r < 8; r++) {
            int i = indiceTipoSanguineo(TIPOS[d].abo, TIPOS[d].rh);
            int j = indiceTipoSanguineo(TIPOS[r].abo, TIPOS[r].rh);
            VERIFICAR(matrizCompatibilidade[componente][i][j] == esperado[d][r]);
        }
    }
}

static void componente_por_nome_reconhece_os_quatro(void) {
    VERIFICAR(componentePorNome("HEMACIAS") == HEMACIAS);
    VERIFICAR(componentePorNome("PLASMA") == PLASMA);
    VERIFICAR(componentePorNome("PLAQUETAS") == PLAQUETAS);
    VERIFICAR(componentePorNome("CRIOPRECIPITADO") == CRIOPRECIPITADO);
}

static void componente_por_nome_desconhecido_ou_null_retorna_menos_um(void) {
    VERIFICAR(componentePorNome("SANGUE TOTAL") == -1);
    VERIFICAR(componentePorNome("hemacias") == -1);
    VERIFICAR(componentePorNome("") == -1);
    VERIFICAR(componentePorNome(NULL) == -1);
}

static void hemacias_seguem_a_tabela_nas_64_combinacoes(void) {
    verificarTabela(HEMACIAS, ESPERADO_HEMACIAS, "HEMACIAS");
}

static void plaquetas_seguem_a_tabela_nas_64_combinacoes(void) {
    verificarTabela(PLAQUETAS, ESPERADO_PLAQUETAS, "PLAQUETAS");
}

static void plasma_segue_a_tabela_nas_64_combinacoes(void) {
    verificarTabela(PLASMA, ESPERADO_PLASMA, "PLASMA");
}

static void crioprecipitado_segue_a_tabela_do_plasma(void) {
    verificarTabela(CRIOPRECIPITADO, ESPERADO_PLASMA, "CRIOPRECIPITADO");
}

static void matriz_e_consultada_pelo_indice_do_tipo(void) {
    verificarMatriz(HEMACIAS, ESPERADO_HEMACIAS);
    verificarMatriz(PLAQUETAS, ESPERADO_PLAQUETAS);
    verificarMatriz(PLASMA, ESPERADO_PLASMA);
    verificarMatriz(CRIOPRECIPITADO, ESPERADO_PLASMA);
}

static void o_negativo_doa_hemacias_para_todos(void) {
    for (int r = 0; r < 8; r++) {
        VERIFICAR(ehCompativel(HEMACIAS, ABO_O, RH_NEGATIVO, TIPOS[r].abo, TIPOS[r].rh));
    }
}

static void ab_positivo_recebe_hemacias_de_todos(void) {
    for (int d = 0; d < 8; d++) {
        VERIFICAR(ehCompativel(HEMACIAS, TIPOS[d].abo, TIPOS[d].rh, ABO_AB, RH_POSITIVO));
    }
}

static void ab_doa_plasma_para_todos_e_o_recebe_de_todos(void) {
    for (int t = 0; t < 8; t++) {
        VERIFICAR(ehCompativel(PLASMA, ABO_AB, RH_POSITIVO, TIPOS[t].abo, TIPOS[t].rh));
        VERIFICAR(ehCompativel(PLASMA, TIPOS[t].abo, TIPOS[t].rh, ABO_O, RH_NEGATIVO));
    }
}

static void plasma_ignora_o_fator_rh(void) {
    VERIFICAR(ehCompativel(PLASMA, ABO_A, RH_POSITIVO, ABO_A, RH_NEGATIVO));
    VERIFICAR(ehCompativel(CRIOPRECIPITADO, ABO_B, RH_POSITIVO, ABO_O, RH_NEGATIVO));
}

static void rh_positivo_nao_doa_hemacias_nem_plaquetas_para_rh_negativo(void) {
    VERIFICAR(!ehCompativel(HEMACIAS, ABO_A, RH_POSITIVO, ABO_A, RH_NEGATIVO));
    VERIFICAR(!ehCompativel(HEMACIAS, ABO_O, RH_POSITIVO, ABO_O, RH_NEGATIVO));
    VERIFICAR(!ehCompativel(PLAQUETAS, ABO_AB, RH_POSITIVO, ABO_AB, RH_NEGATIVO));
}

static void a_e_b_nao_sao_compativeis_entre_si(void) {
    VERIFICAR(!ehCompativel(HEMACIAS, ABO_A, RH_NEGATIVO, ABO_B, RH_POSITIVO));
    VERIFICAR(!ehCompativel(PLASMA, ABO_B, RH_NEGATIVO, ABO_A, RH_POSITIVO));
}

static void valores_fora_dos_enums_retornam_false(void) {
    VERIFICAR(!ehCompativel((TipoHemocomponente) 9, ABO_O, RH_NEGATIVO, ABO_O, RH_NEGATIVO));
    VERIFICAR(!ehCompativel(HEMACIAS, (TipoABO) 9, RH_NEGATIVO, ABO_O, RH_NEGATIVO));
    VERIFICAR(!ehCompativel(HEMACIAS, ABO_O, RH_NEGATIVO, ABO_O, (FatorRh) 9));
}

static void bolsa_atende_requisicao_compativel(void) {
    Bolsa bolsa = criarBolsaCompleta(1, 10, ABO_O, RH_NEGATIVO, "HEMACIAS", 1);
    Requisicao req = criarRequisicaoCompleta(1, 20, ABO_B, RH_POSITIVO, "HEMACIAS");
    VERIFICAR(bolsaAtendeRequisicao(&bolsa, &req));
}

static void bolsa_de_plasma_usa_a_regra_do_plasma(void) {
    Bolsa bolsa = criarBolsaCompleta(1, 10, ABO_AB, RH_POSITIVO, "PLASMA", 1);
    Requisicao req = criarRequisicaoCompleta(1, 20, ABO_O, RH_NEGATIVO, "PLASMA");
    VERIFICAR(bolsaAtendeRequisicao(&bolsa, &req));
}

static void bolsa_nao_atende_tipo_sanguineo_incompativel(void) {
    Bolsa bolsa = criarBolsaCompleta(1, 10, ABO_A, RH_POSITIVO, "HEMACIAS", 1);
    Requisicao req = criarRequisicaoCompleta(1, 20, ABO_O, RH_POSITIVO, "HEMACIAS");
    VERIFICAR(!bolsaAtendeRequisicao(&bolsa, &req));
}

static void bolsa_nao_atende_componente_diferente(void) {
    Bolsa bolsa = criarBolsaCompleta(1, 10, ABO_O, RH_NEGATIVO, "PLASMA", 1);
    Requisicao req = criarRequisicaoCompleta(1, 20, ABO_O, RH_NEGATIVO, "HEMACIAS");
    VERIFICAR(!bolsaAtendeRequisicao(&bolsa, &req));
}

static void bolsa_nao_atende_componente_desconhecido(void) {
    Bolsa bolsa = criarBolsaCompleta(1, 10, ABO_O, RH_NEGATIVO, "SANGUE TOTAL", 1);
    Requisicao req = criarRequisicaoCompleta(1, 20, ABO_O, RH_NEGATIVO, "SANGUE TOTAL");
    VERIFICAR(!bolsaAtendeRequisicao(&bolsa, &req));
}

static void bolsa_atende_requisicao_com_parametros_null(void) {
    Bolsa bolsa = criarBolsa(1, 10);
    Requisicao req = criarRequisicao(1, 20);
    VERIFICAR(!bolsaAtendeRequisicao(NULL, &req));
    VERIFICAR(!bolsaAtendeRequisicao(&bolsa, NULL));
}

int main(void) {
    printf("== Compatibilidade ABO/Rh ==\n");
    EXECUTAR(componente_por_nome_reconhece_os_quatro);
    EXECUTAR(componente_por_nome_desconhecido_ou_null_retorna_menos_um);
    EXECUTAR(hemacias_seguem_a_tabela_nas_64_combinacoes);
    EXECUTAR(plaquetas_seguem_a_tabela_nas_64_combinacoes);
    EXECUTAR(plasma_segue_a_tabela_nas_64_combinacoes);
    EXECUTAR(crioprecipitado_segue_a_tabela_do_plasma);
    EXECUTAR(matriz_e_consultada_pelo_indice_do_tipo);
    EXECUTAR(o_negativo_doa_hemacias_para_todos);
    EXECUTAR(ab_positivo_recebe_hemacias_de_todos);
    EXECUTAR(ab_doa_plasma_para_todos_e_o_recebe_de_todos);
    EXECUTAR(plasma_ignora_o_fator_rh);
    EXECUTAR(rh_positivo_nao_doa_hemacias_nem_plaquetas_para_rh_negativo);
    EXECUTAR(a_e_b_nao_sao_compativeis_entre_si);
    EXECUTAR(valores_fora_dos_enums_retornam_false);
    EXECUTAR(bolsa_atende_requisicao_compativel);
    EXECUTAR(bolsa_de_plasma_usa_a_regra_do_plasma);
    EXECUTAR(bolsa_nao_atende_tipo_sanguineo_incompativel);
    EXECUTAR(bolsa_nao_atende_componente_diferente);
    EXECUTAR(bolsa_nao_atende_componente_desconhecido);
    EXECUTAR(bolsa_atende_requisicao_com_parametros_null);
    return FINALIZAR();
}