#include "teste_util.h"
#include "lista_estoque.h"

static void montarLista(ListaEstoque *lista, const long long *ids, int n) {
    inicializarLista(lista);
    for (int i = 0; i < n; i++) {
        adicionarBolsa(lista, criarBolsaCompleta(ids[i], 30, ABO_A, RH_POSITIVO, "HEMACIAS", 10));
    }
}

static int listaTemOrdem(const ListaEstoque *lista, const long long *ids, int n) {
    const NoBolsa *atual = lista->inicio;
    for (int i = 0; i < n; i++) {
        if (atual == NULL || atual->dados.id != ids[i]) {
            return 0;
        }
        atual = atual->proximo;
    }
    return atual == NULL && lista->quantidade == (size_t) n;
}

static void lista_inicializada_fica_vazia(void) {
    ListaEstoque lista;
    inicializarLista(&lista);
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_inicializar_com_null_nao_falha(void) {
    inicializarLista(NULL);
    VERIFICAR(1);
}

static void lista_adicionar_em_lista_vazia(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    VERIFICAR(adicionarBolsa(&lista, criarBolsaCompleta(1, 30, ABO_A, RH_POSITIVO, "HEMACIAS", 10)));
    VERIFICAR(lista.quantidade == 1);
    VERIFICAR(lista.inicio != NULL);
    VERIFICAR(lista.inicio->dados.id == 1);
    VERIFICAR(lista.inicio->proximo == NULL);

    liberarLista(&lista);
}

static void lista_adicionar_insere_no_inicio(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3};
    montarLista(&lista, ids, 3);

    long long esperado[] = {3, 2, 1};
    VERIFICAR(listaTemOrdem(&lista, esperado, 3));

    liberarLista(&lista);
}

static void lista_adicionar_copia_os_dados_da_bolsa(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    Bolsa original = criarBolsaCompleta(7, 30, ABO_A, RH_POSITIVO, "PLAQUETAS", 10);
    adicionarBolsa(&lista, original);
    original.volume_ml = 1.0;

    VERIFICAR(lista.inicio->dados.volume_ml == 450.0);
    VERIFICAR(strcmp(lista.inicio->dados.tipo_componente, "PLAQUETAS") == 0);

    liberarLista(&lista);
}

static void lista_adicionar_com_lista_null_retorna_false(void) {
    VERIFICAR(!adicionarBolsa(NULL, criarBolsaCompleta(1, 30, ABO_A, RH_POSITIVO, "HEMACIAS", 10)));
}

static void lista_buscar_existente_retorna_dados(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3};
    montarLista(&lista, ids, 3);

    Bolsa encontrada = {0};
    VERIFICAR(buscarBolsaPorId(&lista, 2, &encontrada));
    VERIFICAR(encontrada.id == 2);
    VERIFICAR(encontrada.volume_ml == 450.0);

    liberarLista(&lista);
}

static void lista_buscar_inexistente_retorna_false(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2};
    montarLista(&lista, ids, 2);

    Bolsa encontrada = {0};
    VERIFICAR(!buscarBolsaPorId(&lista, 99, &encontrada));

    liberarLista(&lista);
}

static void lista_buscar_em_lista_vazia_retorna_false(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    Bolsa encontrada;
    VERIFICAR(!buscarBolsaPorId(&lista, 1, &encontrada));
}

static void lista_buscar_com_parametros_null_retorna_false(void) {
    ListaEstoque lista;
    long long ids[] = {1};
    montarLista(&lista, ids, 1);

    Bolsa encontrada;
    VERIFICAR(!buscarBolsaPorId(NULL, 1, &encontrada));
    VERIFICAR(!buscarBolsaPorId(&lista, 1, NULL));

    liberarLista(&lista);
}

static void lista_buscar_devolve_copia_e_nao_altera_a_lista(void) {
    ListaEstoque lista;
    long long ids[] = {1};
    montarLista(&lista, ids, 1);

    Bolsa encontrada;
    buscarBolsaPorId(&lista, 1, &encontrada);
    encontrada.volume_ml = 0.0;

    VERIFICAR(lista.inicio->dados.volume_ml == 450.0);
    VERIFICAR(lista.quantidade == 1);

    liberarLista(&lista);
}

static void lista_remover_primeiro(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3};
    montarLista(&lista, ids, 3);

    VERIFICAR(removerBolsaPorId(&lista, 3));
    long long esperado[] = {2, 1};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_do_meio(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3};
    montarLista(&lista, ids, 3);

    VERIFICAR(removerBolsaPorId(&lista, 2));
    long long esperado[] = {3, 1};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_ultimo(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3};
    montarLista(&lista, ids, 3);

    VERIFICAR(removerBolsaPorId(&lista, 1));
    long long esperado[] = {3, 2};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_unico_deixa_lista_vazia(void) {
    ListaEstoque lista;
    long long ids[] = {1};
    montarLista(&lista, ids, 1);

    VERIFICAR(removerBolsaPorId(&lista, 1));
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_remover_inexistente_nao_altera_lista(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2};
    montarLista(&lista, ids, 2);

    VERIFICAR(!removerBolsaPorId(&lista, 99));
    long long esperado[] = {2, 1};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_em_lista_vazia_ou_null(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    VERIFICAR(!removerBolsaPorId(&lista, 1));
    VERIFICAR(!removerBolsaPorId(NULL, 1));
}

static void lista_remover_todas_uma_a_uma(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3, 4, 5};
    montarLista(&lista, ids, 5);

    for (int i = 0; i < 5; i++) {
        VERIFICAR(removerBolsaPorId(&lista, ids[i]));
    }
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_liberar_esvazia_e_permite_reuso(void) {
    ListaEstoque lista;
    long long ids[] = {1, 2, 3};
    montarLista(&lista, ids, 3);

    liberarLista(&lista);
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);

    VERIFICAR(adicionarBolsa(&lista, criarBolsaCompleta(10, 30, ABO_A, RH_POSITIVO, "PLASMA", 10)));
    VERIFICAR(lista.quantidade == 1);

    liberarLista(&lista);
}

static void lista_liberar_vazia_ou_null_nao_falha(void) {
    ListaEstoque lista;
    inicializarLista(&lista);
    liberarLista(&lista);
    liberarLista(NULL);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_com_muitas_bolsas(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    for (long long id = 1; id <= 1000; id++) {
        VERIFICAR(adicionarBolsa(&lista, criarBolsaCompleta(id, 30, ABO_A, RH_POSITIVO, "HEMACIAS", 10)));
    }
    VERIFICAR(lista.quantidade == 1000);

    Bolsa encontrada;
    VERIFICAR(buscarBolsaPorId(&lista, 500, &encontrada));

    liberarLista(&lista);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_preserva_tipo_sanguineo_da_bolsa(void) {
    ListaEstoque lista;
    inicializarLista(&lista);
    adicionarBolsa(&lista, criarBolsaCompleta(7, 10, ABO_B, RH_NEGATIVO, "PLAQUETAS", 1));

    Bolsa encontrada = {0};
    VERIFICAR(buscarBolsaPorId(&lista, 7, &encontrada));
    VERIFICAR(encontrada.abo == ABO_B);
    VERIFICAR(encontrada.rh == RH_NEGATIVO);

    liberarLista(&lista);
}

int main(void) {
    printf("== Lista de estoque ==\n");
    EXECUTAR(lista_inicializada_fica_vazia);
    EXECUTAR(lista_inicializar_com_null_nao_falha);
    EXECUTAR(lista_adicionar_em_lista_vazia);
    EXECUTAR(lista_adicionar_insere_no_inicio);
    EXECUTAR(lista_adicionar_copia_os_dados_da_bolsa);
    EXECUTAR(lista_adicionar_com_lista_null_retorna_false);
    EXECUTAR(lista_buscar_existente_retorna_dados);
    EXECUTAR(lista_buscar_inexistente_retorna_false);
    EXECUTAR(lista_buscar_em_lista_vazia_retorna_false);
    EXECUTAR(lista_buscar_com_parametros_null_retorna_false);
    EXECUTAR(lista_buscar_devolve_copia_e_nao_altera_a_lista);
    EXECUTAR(lista_remover_primeiro);
    EXECUTAR(lista_remover_do_meio);
    EXECUTAR(lista_remover_ultimo);
    EXECUTAR(lista_remover_unico_deixa_lista_vazia);
    EXECUTAR(lista_remover_inexistente_nao_altera_lista);
    EXECUTAR(lista_remover_em_lista_vazia_ou_null);
    EXECUTAR(lista_remover_todas_uma_a_uma);
    EXECUTAR(lista_liberar_esvazia_e_permite_reuso);
    EXECUTAR(lista_liberar_vazia_ou_null_nao_falha);
    EXECUTAR(lista_com_muitas_bolsas);
    EXECUTAR(lista_preserva_tipo_sanguineo_da_bolsa);
    return FINALIZAR();
}
