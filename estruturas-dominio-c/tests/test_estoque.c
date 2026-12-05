#include "teste_util.h"
#include "estoque.h"

static int noEstaNaLista(const ListaEstoque *lista, const NoBolsa *procurado) {
    for (const NoBolsa *atual = lista->inicio; atual != NULL; atual = atual->proximo) {
        if (atual == procurado) {
            return 1;
        }
    }
    return 0;
}

static void estoque_inserir_coloca_na_lista_fefo_e_no_indice(void) {
    Estoque estoque = {0};
    VERIFICAR(estoque_inicializar(&estoque, 8));

    VERIFICAR(estoque_inserir(&estoque, criarBolsa(1, 30)));
    VERIFICAR(estoque_inserir(&estoque, criarBolsa(2, 10)));
    VERIFICAR(estoque_inserir(&estoque, criarBolsa(3, 20)));

    VERIFICAR(estoque.lista.quantidade == 3);
    VERIFICAR(estoque.indice.quantidade == 3);
    VERIFICAR(estoque.lista.inicio != NULL && estoque.lista.inicio->dados.id == 2);

    NoBolsa *no = hash_buscar(&estoque.indice, 3);
    VERIFICAR(no != NULL && no->dados.id == 3);

    estoque_liberar(&estoque);
}

static void estoque_indice_aponta_para_os_nos_da_lista(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    for (long long id = 1; id <= 5; id++) {
        estoque_inserir(&estoque, criarBolsa(id, (int) (10 - id)));
    }

    bool todosNaLista = true;
    for (long long id = 1; id <= 5; id++) {
        NoBolsa *no = hash_buscar(&estoque.indice, id);
        if (no == NULL || !noEstaNaLista(&estoque.lista, no)) {
            todosNaLista = false;
        }
    }
    VERIFICAR(todosNaLista);

    estoque_liberar(&estoque);
}

static void estoque_buscar_por_id(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsaCompleta(7, 12, ABO_O, RH_NEGATIVO, "HEMACIAS", 1));

    Bolsa encontrada = {0};
    VERIFICAR(estoque_buscarPorId(&estoque, 7, &encontrada));
    VERIFICAR(encontrada.id == 7);
    VERIFICAR(encontrada.abo == ABO_O);
    VERIFICAR(!estoque_buscarPorId(&estoque, 99, &encontrada));
    VERIFICAR(!estoque_buscarPorId(NULL, 7, &encontrada));
    VERIFICAR(!estoque_buscarPorId(&estoque, 7, NULL));

    estoque_liberar(&estoque);
}

static void estoque_inserir_id_duplicado_nao_altera_nada(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsa(1, 10));

    VERIFICAR(!estoque_inserir(&estoque, criarBolsa(1, 5)));
    VERIFICAR(estoque.lista.quantidade == 1);
    VERIFICAR(estoque.indice.quantidade == 1);
    VERIFICAR(estoque.lista.inicio != NULL && estoque.lista.inicio->dados.validade_dias == 10);

    estoque_liberar(&estoque);
}

static void estoque_inserir_id_duplicado_com_validade_maior_nao_altera_nada(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsa(1, 10));
    estoque_inserir(&estoque, criarBolsa(2, 15));

    VERIFICAR(!estoque_inserir(&estoque, criarBolsa(1, 30)));
    VERIFICAR(estoque.lista.quantidade == 2);
    VERIFICAR(estoque.indice.quantidade == 2);

    NoBolsa *no = hash_buscar(&estoque.indice, 1);
    VERIFICAR(no != NULL && noEstaNaLista(&estoque.lista, no));
    VERIFICAR(no != NULL && no->dados.validade_dias == 10);

    estoque_liberar(&estoque);
}

static void estoque_inserir_vencida_nao_altera_nada(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);

    VERIFICAR(!estoque_inserir(&estoque, criarBolsa(1, 0)));
    VERIFICAR(estoque.lista.quantidade == 0);
    VERIFICAR(estoque.indice.quantidade == 0);
    VERIFICAR(!estoque_inserir(NULL, criarBolsa(2, 10)));

    estoque_liberar(&estoque);
}

static void estoque_remover_tira_da_lista_e_do_indice(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsa(1, 10));
    estoque_inserir(&estoque, criarBolsa(2, 20));
    estoque_inserir(&estoque, criarBolsa(3, 30));

    Bolsa removida = {0};
    VERIFICAR(estoque_remover(&estoque, 2, &removida));
    VERIFICAR(removida.id == 2);
    VERIFICAR(estoque.lista.quantidade == 2);
    VERIFICAR(estoque.indice.quantidade == 2);
    VERIFICAR(hash_buscar(&estoque.indice, 2) == NULL);

    Bolsa encontrada;
    VERIFICAR(!buscarBolsaPorId(&estoque.lista, 2, &encontrada));
    VERIFICAR(estoque.lista.inicio != NULL && estoque.lista.inicio->dados.id == 1);
    VERIFICAR(estoque.lista.inicio != NULL && estoque.lista.inicio->proximo != NULL &&
              estoque.lista.inicio->proximo->dados.id == 3);

    estoque_liberar(&estoque);
}

static void estoque_remover_inexistente_nao_altera_nada(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsa(1, 10));

    Bolsa removida;
    VERIFICAR(!estoque_remover(&estoque, 99, &removida));
    VERIFICAR(!estoque_remover(NULL, 1, &removida));
    VERIFICAR(estoque.lista.quantidade == 1);
    VERIFICAR(estoque.indice.quantidade == 1);

    estoque_liberar(&estoque);
}

static void estoque_remover_aceita_saida_null(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsa(1, 10));

    VERIFICAR(estoque_remover(&estoque, 1, NULL));
    VERIFICAR(estoque.lista.quantidade == 0);
    VERIFICAR(estoque.indice.quantidade == 0);

    estoque_liberar(&estoque);
}

static void estoque_lista_e_indice_continuam_sincronizados(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 4);

    for (long long id = 1; id <= 200; id++) {
        estoque_inserir(&estoque, criarBolsa(id, (int) ((id * 13) % 50) + 1));
    }
    for (long long id = 2; id <= 200; id += 2) {
        estoque_remover(&estoque, id, NULL);
    }

    VERIFICAR(estoque.lista.quantidade == 100);
    VERIFICAR(estoque.indice.quantidade == 100);

    bool sincronizado = true;
    for (const NoBolsa *atual = estoque.lista.inicio; atual != NULL; atual = atual->proximo) {
        if (hash_buscar(&estoque.indice, atual->dados.id) != atual) {
            sincronizado = false;
        }
        if (atual->proximo != NULL && atual->dados.validade_dias > atual->proximo->dados.validade_dias) {
            sincronizado = false;
        }
    }
    VERIFICAR(sincronizado);

    estoque_liberar(&estoque);
}

static void estoque_liberar_esvazia_lista_e_indice(void) {
    Estoque estoque = {0};
    estoque_inicializar(&estoque, 8);
    estoque_inserir(&estoque, criarBolsa(1, 10));
    estoque_inserir(&estoque, criarBolsa(2, 20));

    estoque_liberar(&estoque);
    VERIFICAR(estoque.lista.inicio == NULL);
    VERIFICAR(estoque.lista.quantidade == 0);
    VERIFICAR(estoque.indice.baldes == NULL);
    VERIFICAR(estoque.indice.quantidade == 0);
    estoque_liberar(NULL);
}

int main(void) {
    printf("== Estoque (lista FEFO + indice hash) ==\n");
    EXECUTAR(estoque_inserir_coloca_na_lista_fefo_e_no_indice);
    EXECUTAR(estoque_indice_aponta_para_os_nos_da_lista);
    EXECUTAR(estoque_buscar_por_id);
    EXECUTAR(estoque_inserir_id_duplicado_nao_altera_nada);
    EXECUTAR(estoque_inserir_id_duplicado_com_validade_maior_nao_altera_nada);
    EXECUTAR(estoque_inserir_vencida_nao_altera_nada);
    EXECUTAR(estoque_remover_tira_da_lista_e_do_indice);
    EXECUTAR(estoque_remover_inexistente_nao_altera_nada);
    EXECUTAR(estoque_remover_aceita_saida_null);
    EXECUTAR(estoque_lista_e_indice_continuam_sincronizados);
    EXECUTAR(estoque_liberar_esvazia_lista_e_indice);
    return FINALIZAR();
}
