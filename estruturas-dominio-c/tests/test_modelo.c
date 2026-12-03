#include "teste_util.h"

static const TipoABO TODOS_ABO[] = {ABO_A, ABO_B, ABO_AB, ABO_O};
static const FatorRh TODOS_RH[] = {RH_POSITIVO, RH_NEGATIVO};

static void tipos_sanguineos_tem_indices_de_0_a_7(void) {
    for (int a = 0; a < 4; a++) {
        for (int r = 0; r < 2; r++) {
            int indice = indiceTipoSanguineo(TODOS_ABO[a], TODOS_RH[r]);
            VERIFICAR(indice >= 0 && indice < 8);
        }
    }
}

static void tipos_sanguineos_tem_indices_distintos(void) {
    bool usado[8] = {false};
    int distintos = 0;
    for (int a = 0; a < 4; a++) {
        for (int r = 0; r < 2; r++) {
            int indice = indiceTipoSanguineo(TODOS_ABO[a], TODOS_RH[r]);
            if (indice >= 0 && indice < 8 && !usado[indice]) {
                usado[indice] = true;
                distintos++;
            }
        }
    }
    VERIFICAR(distintos == 8);
}

static void indice_do_tipo_sanguineo_e_estavel(void) {
    VERIFICAR(indiceTipoSanguineo(ABO_O, RH_NEGATIVO) == indiceTipoSanguineo(ABO_O, RH_NEGATIVO));
    VERIFICAR(indiceTipoSanguineo(ABO_A, RH_POSITIVO) != indiceTipoSanguineo(ABO_A, RH_NEGATIVO));
    VERIFICAR(indiceTipoSanguineo(ABO_A, RH_POSITIVO) != indiceTipoSanguineo(ABO_B, RH_POSITIVO));
}

static void bolsa_guarda_tipo_sanguineo(void) {
    Bolsa bolsa = criarBolsaCompleta(1, 10, ABO_O, RH_NEGATIVO, "HEMACIAS", 1);
    VERIFICAR(bolsa.abo == ABO_O);
    VERIFICAR(bolsa.rh == RH_NEGATIVO);
}

static void bolsa_mantem_os_campos_da_unidade_1(void) {
    Bolsa bolsa = criarBolsaCompleta(1001, 30, ABO_A, RH_POSITIVO, "PLAQUETAS", 10);
    VERIFICAR(bolsa.id == 1001);
    VERIFICAR(bolsa.instituicao_atual_id == 10);
    VERIFICAR(strcmp(bolsa.tipo_componente, "PLAQUETAS") == 0);
    VERIFICAR(bolsa.volume_ml == 450.0);
    VERIFICAR(bolsa.validade_dias == 30);
    VERIFICAR(!bolsa.em_transito);
}

static void requisicao_guarda_tipo_sanguineo(void) {
    Requisicao req = criarRequisicaoCompleta(1, 20, ABO_AB, RH_POSITIVO, "HEMACIAS");
    VERIFICAR(req.abo == ABO_AB);
    VERIFICAR(req.rh == RH_POSITIVO);
}

static void requisicao_mantem_os_campos_da_unidade_1(void) {
    Requisicao req = criarRequisicaoCompleta(5001, 20, ABO_B, RH_NEGATIVO, "PLASMA");
    VERIFICAR(req.id == 5001);
    VERIFICAR(req.hospital_id == 20);
    VERIFICAR(strcmp(req.tipo_componente, "PLASMA") == 0);
    VERIFICAR(req.volume_ml == 450.0);
}

static void instituicao_guarda_id_e_municipio(void) {
    Instituicao inst;
    definirInstituicao(&inst, 20, "Jaboatão dos Guararapes");
    VERIFICAR(inst.id == 20);
    VERIFICAR(strcmp(inst.municipio, "Jaboatão dos Guararapes") == 0);
}

static void instituicao_comporta_nome_de_municipio_longo(void) {
    Instituicao inst;
    VERIFICAR(sizeof(inst.municipio) >= 64);
    definirInstituicao(&inst, 1, "Santa Maria da Boa Vista do Sertão do São Francisco");
    VERIFICAR(strcmp(inst.municipio, "Santa Maria da Boa Vista do Sertão do São Francisco") == 0);
}

static void buscar_instituicao_existente(void) {
    Instituicao tabela[3];
    definirInstituicao(&tabela[0], 1, "Recife");
    definirInstituicao(&tabela[1], 20, "Caruaru");
    definirInstituicao(&tabela[2], 30, "Olinda");

    const Instituicao *encontrada = buscarInstituicao(tabela, 3, 20);

    VERIFICAR(encontrada == &tabela[1]);
    VERIFICAR(encontrada != NULL && strcmp(encontrada->municipio, "Caruaru") == 0);
}

static void buscar_instituicao_na_primeira_e_na_ultima_posicao(void) {
    Instituicao tabela[3];
    definirInstituicao(&tabela[0], 1, "Recife");
    definirInstituicao(&tabela[1], 20, "Caruaru");
    definirInstituicao(&tabela[2], 30, "Olinda");

    VERIFICAR(buscarInstituicao(tabela, 3, 1) == &tabela[0]);
    VERIFICAR(buscarInstituicao(tabela, 3, 30) == &tabela[2]);
}

static void buscar_instituicao_inexistente_retorna_null(void) {
    Instituicao tabela[2];
    definirInstituicao(&tabela[0], 1, "Recife");
    definirInstituicao(&tabela[1], 20, "Caruaru");

    VERIFICAR(buscarInstituicao(tabela, 2, 99) == NULL);
}

static void buscar_instituicao_respeita_o_tamanho_informado(void) {
    Instituicao tabela[3];
    definirInstituicao(&tabela[0], 1, "Recife");
    definirInstituicao(&tabela[1], 20, "Caruaru");
    definirInstituicao(&tabela[2], 30, "Olinda");

    VERIFICAR(buscarInstituicao(tabela, 2, 30) == NULL);
}

static void buscar_instituicao_em_tabela_vazia_ou_null(void) {
    Instituicao tabela[1];
    definirInstituicao(&tabela[0], 1, "Recife");

    VERIFICAR(buscarInstituicao(tabela, 0, 1) == NULL);
    VERIFICAR(buscarInstituicao(NULL, 3, 1) == NULL);
}

int main(void) {
    printf("== Card 1: modelo de dominio ==\n");
    EXECUTAR(tipos_sanguineos_tem_indices_de_0_a_7);
    EXECUTAR(tipos_sanguineos_tem_indices_distintos);
    EXECUTAR(indice_do_tipo_sanguineo_e_estavel);
    EXECUTAR(bolsa_guarda_tipo_sanguineo);
    EXECUTAR(bolsa_mantem_os_campos_da_unidade_1);
    EXECUTAR(requisicao_guarda_tipo_sanguineo);
    EXECUTAR(requisicao_mantem_os_campos_da_unidade_1);
    EXECUTAR(instituicao_guarda_id_e_municipio);
    EXECUTAR(instituicao_comporta_nome_de_municipio_longo);
    EXECUTAR(buscar_instituicao_existente);
    EXECUTAR(buscar_instituicao_na_primeira_e_na_ultima_posicao);
    EXECUTAR(buscar_instituicao_inexistente_retorna_null);
    EXECUTAR(buscar_instituicao_respeita_o_tamanho_informado);
    EXECUTAR(buscar_instituicao_em_tabela_vazia_ou_null);
    return FINALIZAR();
}
