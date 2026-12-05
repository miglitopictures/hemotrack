#include "teste_util.h"
#include "fila_requisicoes.h"

static void fila_inicializada_fica_vazia(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    VERIFICAR(fila.inicio == NULL);
    VERIFICAR(fila.fim == NULL);
    VERIFICAR(fila.quantidade == 0);
}

static void fila_inicializar_com_null_nao_falha(void) {
    inicializarFila(NULL);
    VERIFICAR(1);
}

static void fila_enfileirar_em_fila_vazia(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);

    VERIFICAR(enfileirarRequisicao(&fila, criarRequisicao(1, 20)));
    VERIFICAR(fila.quantidade == 1);
    VERIFICAR(fila.inicio != NULL);
    VERIFICAR(fila.inicio == fila.fim);
    VERIFICAR(fila.fim->proximo == NULL);

    liberarFila(&fila);
}

static void fila_enfileirar_atualiza_o_fim(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);

    enfileirarRequisicao(&fila, criarRequisicao(1, 20));
    enfileirarRequisicao(&fila, criarRequisicao(2, 30));
    enfileirarRequisicao(&fila, criarRequisicao(3, 40));

    VERIFICAR(fila.quantidade == 3);
    VERIFICAR(fila.inicio->dados.id == 1);
    VERIFICAR(fila.fim->dados.id == 3);
    VERIFICAR(fila.fim->proximo == NULL);

    liberarFila(&fila);
}

static void fila_enfileirar_com_fila_null_retorna_false(void) {
    VERIFICAR(!enfileirarRequisicao(NULL, criarRequisicao(1, 20)));
}

static void fila_desenfileirar_respeita_fifo(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    for (long long id = 1; id <= 3; id++) {
        enfileirarRequisicao(&fila, criarRequisicao(id, 20));
    }

    Requisicao req;
    for (long long id = 1; id <= 3; id++) {
        VERIFICAR(desenfileirarRequisicao(&fila, &req));
        VERIFICAR(req.id == id);
    }

    liberarFila(&fila);
}

static void fila_desenfileirar_devolve_os_dados(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    enfileirarRequisicao(&fila, criarRequisicao(5001, 20));

    Requisicao req = {0};
    VERIFICAR(desenfileirarRequisicao(&fila, &req));
    VERIFICAR(req.id == 5001);
    VERIFICAR(req.hospital_id == 20);
    VERIFICAR(req.volume_ml == 450.0);
    VERIFICAR(strcmp(req.tipo_componente, "HEMACIAS") == 0);

    liberarFila(&fila);
}

static void fila_esvaziar_zera_inicio_e_fim(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    enfileirarRequisicao(&fila, criarRequisicao(1, 20));
    enfileirarRequisicao(&fila, criarRequisicao(2, 20));

    Requisicao req;
    desenfileirarRequisicao(&fila, &req);
    desenfileirarRequisicao(&fila, &req);

    VERIFICAR(fila.inicio == NULL);
    VERIFICAR(fila.fim == NULL);
    VERIFICAR(fila.quantidade == 0);
}

static void fila_desenfileirar_vazia_retorna_false(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);

    Requisicao req;
    VERIFICAR(!desenfileirarRequisicao(&fila, &req));
    VERIFICAR(fila.quantidade == 0);
}

static void fila_desenfileirar_com_parametros_null_retorna_false(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    enfileirarRequisicao(&fila, criarRequisicao(1, 20));

    Requisicao req;
    VERIFICAR(!desenfileirarRequisicao(NULL, &req));
    VERIFICAR(!desenfileirarRequisicao(&fila, NULL));
    VERIFICAR(fila.quantidade == 1);

    liberarFila(&fila);
}

static void fila_frente_devolve_a_proxima_sem_remover(void) {
    FilaRequisicoes fila = {0};
    inicializarFila(&fila);
    enfileirarRequisicao(&fila, criarRequisicao(1, 20));
    enfileirarRequisicao(&fila, criarRequisicao(2, 30));

    Requisicao req = {0};
    VERIFICAR(frenteRequisicao(&fila, &req));
    VERIFICAR(req.id == 1);
    VERIFICAR(req.hospital_id == 20);
    VERIFICAR(fila.quantidade == 2);
    VERIFICAR(fila.inicio != NULL && fila.inicio->dados.id == 1);

    liberarFila(&fila);
}

static void fila_frente_vazia_ou_null_retorna_false(void) {
    FilaRequisicoes fila = {0};
    inicializarFila(&fila);
    Requisicao req = criarRequisicao(42, 20);

    VERIFICAR(!frenteRequisicao(&fila, &req));
    VERIFICAR(!frenteRequisicao(NULL, &req));
    VERIFICAR(req.id == 42);

    enfileirarRequisicao(&fila, criarRequisicao(1, 20));
    VERIFICAR(!frenteRequisicao(&fila, NULL));
    VERIFICAR(fila.quantidade == 1);

    liberarFila(&fila);
}

static void fila_reutilizada_depois_de_esvaziar(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    Requisicao req;

    enfileirarRequisicao(&fila, criarRequisicao(1, 20));
    desenfileirarRequisicao(&fila, &req);

    VERIFICAR(enfileirarRequisicao(&fila, criarRequisicao(2, 20)));
    VERIFICAR(fila.inicio == fila.fim);
    VERIFICAR(desenfileirarRequisicao(&fila, &req));
    VERIFICAR(req.id == 2);

    liberarFila(&fila);
}

static void fila_operacoes_intercaladas(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    Requisicao req;

    enfileirarRequisicao(&fila, criarRequisicao(1, 20));
    enfileirarRequisicao(&fila, criarRequisicao(2, 20));
    desenfileirarRequisicao(&fila, &req);
    VERIFICAR(req.id == 1);

    enfileirarRequisicao(&fila, criarRequisicao(3, 20));
    desenfileirarRequisicao(&fila, &req);
    VERIFICAR(req.id == 2);
    desenfileirarRequisicao(&fila, &req);
    VERIFICAR(req.id == 3);

    VERIFICAR(fila.quantidade == 0);
    liberarFila(&fila);
}

static void fila_liberar_esvazia(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    for (long long id = 1; id <= 5; id++) {
        enfileirarRequisicao(&fila, criarRequisicao(id, 20));
    }

    liberarFila(&fila);
    VERIFICAR(fila.inicio == NULL);
    VERIFICAR(fila.fim == NULL);
    VERIFICAR(fila.quantidade == 0);
}

static void fila_liberar_vazia_ou_null_nao_falha(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    liberarFila(&fila);
    liberarFila(NULL);
    VERIFICAR(fila.quantidade == 0);
}

static void fila_preserva_tipo_sanguineo_da_requisicao(void) {
    FilaRequisicoes fila;
    inicializarFila(&fila);
    enfileirarRequisicao(&fila, criarRequisicaoCompleta(5, 20, ABO_O, RH_POSITIVO, "PLASMA"));

    Requisicao req = {0};
    VERIFICAR(desenfileirarRequisicao(&fila, &req));
    VERIFICAR(req.abo == ABO_O);
    VERIFICAR(req.rh == RH_POSITIVO);
    VERIFICAR(strcmp(req.tipo_componente, "PLASMA") == 0);

    liberarFila(&fila);
}

int main(void) {
    printf("== Fila de requisicoes ==\n");
    EXECUTAR(fila_inicializada_fica_vazia);
    EXECUTAR(fila_inicializar_com_null_nao_falha);
    EXECUTAR(fila_enfileirar_em_fila_vazia);
    EXECUTAR(fila_enfileirar_atualiza_o_fim);
    EXECUTAR(fila_enfileirar_com_fila_null_retorna_false);
    EXECUTAR(fila_desenfileirar_respeita_fifo);
    EXECUTAR(fila_desenfileirar_devolve_os_dados);
    EXECUTAR(fila_esvaziar_zera_inicio_e_fim);
    EXECUTAR(fila_desenfileirar_vazia_retorna_false);
    EXECUTAR(fila_desenfileirar_com_parametros_null_retorna_false);
    EXECUTAR(fila_frente_devolve_a_proxima_sem_remover);
    EXECUTAR(fila_frente_vazia_ou_null_retorna_false);
    EXECUTAR(fila_reutilizada_depois_de_esvaziar);
    EXECUTAR(fila_operacoes_intercaladas);
    EXECUTAR(fila_liberar_esvazia);
    EXECUTAR(fila_liberar_vazia_ou_null_nao_falha);
    EXECUTAR(fila_preserva_tipo_sanguineo_da_requisicao);
    return FINALIZAR();
}