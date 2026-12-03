#include "teste_util.h"
#include "lista_estoque.h"

static void montarLista(ListaEstoque *lista, const int *validades, int n) {
    inicializarLista(lista);
    for (int i = 0; i < n; i++) {
        inserirBolsaFEFO(lista, criarBolsa(i + 1, validades[i]));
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

static int listaOrdenadaPorValidade(const ListaEstoque *lista) {
    const NoBolsa *atual = lista->inicio;
    while (atual != NULL && atual->proximo != NULL) {
        if (atual->dados.validade_dias > atual->proximo->dados.validade_dias) {
            return 0;
        }
        atual = atual->proximo;
    }
    return 1;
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

static void fefo_inserir_em_lista_vazia(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    VERIFICAR(inserirBolsaFEFO(&lista, criarBolsa(1, 10)));
    VERIFICAR(lista.quantidade == 1);
    VERIFICAR(lista.inicio != NULL && lista.inicio->dados.id == 1);
    VERIFICAR(lista.inicio != NULL && lista.inicio->proximo == NULL);

    liberarLista(&lista);
}

static void fefo_menor_validade_vira_inicio(void) {
    ListaEstoque lista;
    int validades[] = {20, 30, 5};
    montarLista(&lista, validades, 3);

    long long esperado[] = {3, 1, 2};
    VERIFICAR(listaTemOrdem(&lista, esperado, 3));

    liberarLista(&lista);
}

static void fefo_inserir_no_meio(void) {
    ListaEstoque lista;
    int validades[] = {10, 30, 20};
    montarLista(&lista, validades, 3);

    long long esperado[] = {1, 3, 2};
    VERIFICAR(listaTemOrdem(&lista, esperado, 3));

    liberarLista(&lista);
}

static void fefo_inserir_no_fim(void) {
    ListaEstoque lista;
    int validades[] = {10, 20, 30};
    montarLista(&lista, validades, 3);

    long long esperado[] = {1, 2, 3};
    VERIFICAR(listaTemOrdem(&lista, esperado, 3));

    liberarLista(&lista);
}

static void fefo_validades_iguais_mantem_ordem_de_chegada(void) {
    ListaEstoque lista;
    int validades[] = {15, 15, 10, 15};
    montarLista(&lista, validades, 4);

    long long esperado[] = {3, 1, 2, 4};
    VERIFICAR(listaTemOrdem(&lista, esperado, 4));

    liberarLista(&lista);
}

static void fefo_insercoes_fora_de_ordem_resultam_ordenadas(void) {
    ListaEstoque lista;
    int validades[] = {42, 7, 19, 3, 88, 25, 1, 60, 14, 33};
    montarLista(&lista, validades, 10);

    long long esperado[] = {7, 4, 2, 9, 3, 6, 10, 1, 8, 5};
    VERIFICAR(listaTemOrdem(&lista, esperado, 10));

    liberarLista(&lista);
}

static void fefo_rejeita_bolsa_vencida(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    VERIFICAR(!inserirBolsaFEFO(&lista, criarBolsa(1, 0)));
    VERIFICAR(!inserirBolsaFEFO(&lista, criarBolsa(2, -3)));
    VERIFICAR(lista.quantidade == 0);
    VERIFICAR(lista.inicio == NULL);
}

static void fefo_inserir_com_lista_null_retorna_false(void) {
    VERIFICAR(!inserirBolsaFEFO(NULL, criarBolsa(1, 10)));
}

static void fefo_inserir_copia_os_dados_da_bolsa(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    Bolsa original = criarBolsaCompleta(7, 10, ABO_O, RH_NEGATIVO, "PLAQUETAS", 3);
    inserirBolsaFEFO(&lista, original);
    original.volume_ml = 1.0;

    VERIFICAR(lista.inicio != NULL && lista.inicio->dados.volume_ml == 450.0);
    VERIFICAR(lista.inicio != NULL && strcmp(lista.inicio->dados.tipo_componente, "PLAQUETAS") == 0);
    VERIFICAR(lista.inicio != NULL && lista.inicio->dados.instituicao_atual_id == 3);

    liberarLista(&lista);
}

static void fefo_remover_primeira_devolve_a_que_vence_antes(void) {
    ListaEstoque lista;
    int validades[] = {20, 5, 12};
    montarLista(&lista, validades, 3);

    Bolsa retirada = {0};
    VERIFICAR(removerPrimeiraBolsa(&lista, &retirada));
    VERIFICAR(retirada.id == 2);
    VERIFICAR(retirada.validade_dias == 5);

    long long esperado[] = {3, 1};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void fefo_remover_primeira_ate_esvaziar(void) {
    ListaEstoque lista;
    int validades[] = {9, 3, 6};
    montarLista(&lista, validades, 3);

    Bolsa retirada = {0};
    int ordem[3] = {0};
    for (int i = 0; i < 3; i++) {
        VERIFICAR(removerPrimeiraBolsa(&lista, &retirada));
        ordem[i] = retirada.validade_dias;
    }

    VERIFICAR(ordem[0] == 3 && ordem[1] == 6 && ordem[2] == 9);
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);
}

static void fefo_remover_primeira_em_lista_vazia_ou_null(void) {
    ListaEstoque lista;
    inicializarLista(&lista);
    Bolsa retirada;

    VERIFICAR(!removerPrimeiraBolsa(&lista, &retirada));
    VERIFICAR(!removerPrimeiraBolsa(NULL, &retirada));

    inserirBolsaFEFO(&lista, criarBolsa(1, 10));
    VERIFICAR(!removerPrimeiraBolsa(&lista, NULL));
    VERIFICAR(lista.quantidade == 1);

    liberarLista(&lista);
}

static void lista_buscar_existente_retorna_dados(void) {
    ListaEstoque lista;
    int validades[] = {10, 20, 30};
    montarLista(&lista, validades, 3);

    Bolsa encontrada = {0};
    VERIFICAR(buscarBolsaPorId(&lista, 2, &encontrada));
    VERIFICAR(encontrada.id == 2);
    VERIFICAR(encontrada.validade_dias == 20);

    liberarLista(&lista);
}

static void lista_buscar_inexistente_retorna_false(void) {
    ListaEstoque lista;
    int validades[] = {10, 20};
    montarLista(&lista, validades, 2);

    Bolsa encontrada;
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
    int validades[] = {10};
    montarLista(&lista, validades, 1);

    Bolsa encontrada;
    VERIFICAR(!buscarBolsaPorId(NULL, 1, &encontrada));
    VERIFICAR(!buscarBolsaPorId(&lista, 1, NULL));

    liberarLista(&lista);
}

static void lista_buscar_devolve_copia_e_nao_altera_a_lista(void) {
    ListaEstoque lista;
    int validades[] = {10};
    montarLista(&lista, validades, 1);

    Bolsa encontrada;
    buscarBolsaPorId(&lista, 1, &encontrada);
    encontrada.volume_ml = 0.0;

    VERIFICAR(lista.inicio != NULL && lista.inicio->dados.volume_ml == 450.0);
    VERIFICAR(lista.quantidade == 1);

    liberarLista(&lista);
}

static void lista_remover_primeiro(void) {
    ListaEstoque lista;
    int validades[] = {10, 20, 30};
    montarLista(&lista, validades, 3);

    VERIFICAR(removerBolsaPorId(&lista, 1));
    long long esperado[] = {2, 3};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_do_meio(void) {
    ListaEstoque lista;
    int validades[] = {10, 20, 30};
    montarLista(&lista, validades, 3);

    VERIFICAR(removerBolsaPorId(&lista, 2));
    long long esperado[] = {1, 3};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_ultimo(void) {
    ListaEstoque lista;
    int validades[] = {10, 20, 30};
    montarLista(&lista, validades, 3);

    VERIFICAR(removerBolsaPorId(&lista, 3));
    long long esperado[] = {1, 2};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_unico_deixa_lista_vazia(void) {
    ListaEstoque lista;
    int validades[] = {10};
    montarLista(&lista, validades, 1);

    VERIFICAR(removerBolsaPorId(&lista, 1));
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_remover_inexistente_nao_altera_lista(void) {
    ListaEstoque lista;
    int validades[] = {10, 20};
    montarLista(&lista, validades, 2);

    VERIFICAR(!removerBolsaPorId(&lista, 99));
    long long esperado[] = {1, 2};
    VERIFICAR(listaTemOrdem(&lista, esperado, 2));

    liberarLista(&lista);
}

static void lista_remover_em_lista_vazia_ou_null(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    VERIFICAR(!removerBolsaPorId(&lista, 1));
    VERIFICAR(!removerBolsaPorId(NULL, 1));
}

static void lista_remover_mantem_ordem_fefo(void) {
    ListaEstoque lista;
    int validades[] = {40, 10, 30, 20, 50};
    montarLista(&lista, validades, 5);

    removerBolsaPorId(&lista, 3);
    inserirBolsaFEFO(&lista, criarBolsa(6, 25));

    long long esperado[] = {2, 4, 6, 1, 5};
    VERIFICAR(listaTemOrdem(&lista, esperado, 5));

    liberarLista(&lista);
}

static void lista_liberar_esvazia_e_permite_reuso(void) {
    ListaEstoque lista;
    int validades[] = {10, 20, 30};
    montarLista(&lista, validades, 3);

    liberarLista(&lista);
    VERIFICAR(lista.inicio == NULL);
    VERIFICAR(lista.quantidade == 0);

    VERIFICAR(inserirBolsaFEFO(&lista, criarBolsa(10, 5)));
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

static void lista_com_muitas_bolsas_fica_ordenada(void) {
    ListaEstoque lista;
    inicializarLista(&lista);

    bool todasInseridas = true;
    for (long long id = 1; id <= 1000; id++) {
        if (!inserirBolsaFEFO(&lista, criarBolsa(id, (int) ((id * 37) % 97) + 1))) {
            todasInseridas = false;
        }
    }

    VERIFICAR(todasInseridas);

    VERIFICAR(lista.quantidade == 1000);
    VERIFICAR(listaOrdenadaPorValidade(&lista));
    VERIFICAR(lista.inicio != NULL && lista.inicio->dados.validade_dias == 1);

    liberarLista(&lista);
    VERIFICAR(lista.quantidade == 0);
}

static void lista_preserva_tipo_sanguineo_da_bolsa(void) {
    ListaEstoque lista;
    inicializarLista(&lista);
    inserirBolsaFEFO(&lista, criarBolsaCompleta(7, 10, ABO_B, RH_NEGATIVO, "PLAQUETAS", 1));

    Bolsa encontrada = {0};
    VERIFICAR(buscarBolsaPorId(&lista, 7, &encontrada));
    VERIFICAR(encontrada.abo == ABO_B);
    VERIFICAR(encontrada.rh == RH_NEGATIVO);

    liberarLista(&lista);
}

int main(void) {
    printf("== Lista de estoque (FEFO) ==\n");
    EXECUTAR(lista_inicializada_fica_vazia);
    EXECUTAR(lista_inicializar_com_null_nao_falha);
    EXECUTAR(fefo_inserir_em_lista_vazia);
    EXECUTAR(fefo_menor_validade_vira_inicio);
    EXECUTAR(fefo_inserir_no_meio);
    EXECUTAR(fefo_inserir_no_fim);
    EXECUTAR(fefo_validades_iguais_mantem_ordem_de_chegada);
    EXECUTAR(fefo_insercoes_fora_de_ordem_resultam_ordenadas);
    EXECUTAR(fefo_rejeita_bolsa_vencida);
    EXECUTAR(fefo_inserir_com_lista_null_retorna_false);
    EXECUTAR(fefo_inserir_copia_os_dados_da_bolsa);
    EXECUTAR(fefo_remover_primeira_devolve_a_que_vence_antes);
    EXECUTAR(fefo_remover_primeira_ate_esvaziar);
    EXECUTAR(fefo_remover_primeira_em_lista_vazia_ou_null);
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
    EXECUTAR(lista_remover_mantem_ordem_fefo);
    EXECUTAR(lista_liberar_esvazia_e_permite_reuso);
    EXECUTAR(lista_liberar_vazia_ou_null_nao_falha);
    EXECUTAR(lista_com_muitas_bolsas_fica_ordenada);
    EXECUTAR(lista_preserva_tipo_sanguineo_da_bolsa);
    return FINALIZAR();
}