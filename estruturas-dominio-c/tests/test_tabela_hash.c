#include "teste_util.h"
#include "tabela_hash.h"

static int encontrarChavesColidindo(const TabelaHash *tabela, long long *chaves, int quantas) {
    size_t alvo = hash_indice(tabela, 1);
    int encontradas = 0;
    for (long long chave = 1; chave < 100000 && encontradas < quantas; chave++) {
        if (hash_indice(tabela, chave) == alvo) {
            chaves[encontradas++] = chave;
        }
    }
    return encontradas;
}

static void hash_inicializar_com_capacidade(void) {
    TabelaHash tabela = {0};
    VERIFICAR(hash_inicializar(&tabela, 8));
    VERIFICAR(tabela.capacidade == 8);
    VERIFICAR(tabela.quantidade == 0);
    VERIFICAR(tabela.baldes != NULL);
    for (size_t i = 0; i < tabela.capacidade; i++) {
        VERIFICAR(tabela.baldes[i] == NULL);
    }
    hash_liberar(&tabela);
}

static void hash_inicializar_invalido_retorna_false(void) {
    TabelaHash tabela = {0};
    VERIFICAR(!hash_inicializar(&tabela, 0));
    VERIFICAR(!hash_inicializar(NULL, 8));
}

static void hash_indice_fica_dentro_da_capacidade_e_e_deterministico(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 16);

    bool dentro = true;
    bool igual = true;
    for (long long chave = -50; chave <= 1000; chave++) {
        size_t indice = hash_indice(&tabela, chave);
        if (indice >= tabela.capacidade) {
            dentro = false;
        }
        if (indice != hash_indice(&tabela, chave)) {
            igual = false;
        }
    }

    VERIFICAR(dentro);
    VERIFICAR(igual);
    hash_liberar(&tabela);
}

static void hash_inserir_e_buscar(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 8);
    NoBolsa no1 = {.dados = criarBolsa(1, 10)};
    NoBolsa no2 = {.dados = criarBolsa(2, 20)};

    VERIFICAR(hash_inserir(&tabela, 1, &no1));
    VERIFICAR(hash_inserir(&tabela, 2, &no2));
    VERIFICAR(tabela.quantidade == 2);
    VERIFICAR(hash_buscar(&tabela, 1) == &no1);
    VERIFICAR(hash_buscar(&tabela, 2) == &no2);

    hash_liberar(&tabela);
}

static void hash_buscar_inexistente_retorna_null(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 8);
    NoBolsa no = {.dados = criarBolsa(1, 10)};
    hash_inserir(&tabela, 1, &no);

    VERIFICAR(hash_buscar(&tabela, 99) == NULL);
    VERIFICAR(hash_buscar(NULL, 1) == NULL);

    hash_liberar(&tabela);
}

static void hash_inserir_chave_duplicada_retorna_false(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 8);
    NoBolsa no1 = {.dados = criarBolsa(1, 10)};
    NoBolsa outro = {.dados = criarBolsa(1, 30)};

    VERIFICAR(hash_inserir(&tabela, 1, &no1));
    VERIFICAR(!hash_inserir(&tabela, 1, &outro));
    VERIFICAR(tabela.quantidade == 1);
    VERIFICAR(hash_buscar(&tabela, 1) == &no1);

    hash_liberar(&tabela);
}

static void hash_inserir_com_parametros_invalidos_retorna_false(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 8);
    NoBolsa no = {.dados = criarBolsa(1, 10)};

    VERIFICAR(!hash_inserir(NULL, 1, &no));
    VERIFICAR(!hash_inserir(&tabela, 1, NULL));
    VERIFICAR(tabela.quantidade == 0);

    hash_liberar(&tabela);
}

static void hash_chaves_que_colidem_sao_todas_encontradas(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 64);
    long long chaves[3];
    VERIFICAR(encontrarChavesColidindo(&tabela, chaves, 3) == 3);

    NoBolsa nos[3];
    for (int i = 0; i < 3; i++) {
        nos[i].dados = criarBolsa(chaves[i], 10);
        nos[i].proximo = NULL;
        VERIFICAR(hash_inserir(&tabela, chaves[i], &nos[i]));
    }

    for (int i = 0; i < 3; i++) {
        VERIFICAR(hash_buscar(&tabela, chaves[i]) == &nos[i]);
    }

    VERIFICAR(hash_remover(&tabela, chaves[1]));
    VERIFICAR(hash_buscar(&tabela, chaves[1]) == NULL);
    VERIFICAR(hash_buscar(&tabela, chaves[0]) == &nos[0]);
    VERIFICAR(hash_buscar(&tabela, chaves[2]) == &nos[2]);

    VERIFICAR(hash_remover(&tabela, chaves[2]));
    VERIFICAR(hash_buscar(&tabela, chaves[2]) == NULL);
    VERIFICAR(hash_buscar(&tabela, chaves[0]) == &nos[0]);
    VERIFICAR(hash_remover(&tabela, chaves[0]));
    VERIFICAR(hash_buscar(&tabela, chaves[0]) == NULL);
    VERIFICAR(tabela.quantidade == 0);

    hash_liberar(&tabela);
}

static void hash_remover_existente_e_inexistente(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 8);
    NoBolsa no = {.dados = criarBolsa(1, 10)};
    hash_inserir(&tabela, 1, &no);

    VERIFICAR(!hash_remover(&tabela, 99));
    VERIFICAR(tabela.quantidade == 1);
    VERIFICAR(hash_remover(&tabela, 1));
    VERIFICAR(tabela.quantidade == 0);
    VERIFICAR(hash_buscar(&tabela, 1) == NULL);
    VERIFICAR(!hash_remover(&tabela, 1));
    VERIFICAR(!hash_remover(NULL, 1));

    hash_liberar(&tabela);
}

static void hash_redimensiona_ao_passar_do_fator_de_carga(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 4);
    NoBolsa nos[100];

    for (int i = 0; i < 100; i++) {
        nos[i].dados = criarBolsa(i + 1, 10);
        nos[i].proximo = NULL;
        hash_inserir(&tabela, i + 1, &nos[i]);
    }

    VERIFICAR(tabela.quantidade == 100);
    VERIFICAR(tabela.capacidade > 4);
    VERIFICAR((double) tabela.quantidade / (double) tabela.capacidade <= 0.75);

    bool todasEncontradas = true;
    for (int i = 0; i < 100; i++) {
        if (hash_buscar(&tabela, i + 1) != &nos[i]) {
            todasEncontradas = false;
        }
    }
    VERIFICAR(todasEncontradas);

    hash_liberar(&tabela);
}

static void hash_liberar_zera_a_tabela(void) {
    TabelaHash tabela = {0};
    hash_inicializar(&tabela, 8);
    NoBolsa no = {.dados = criarBolsa(1, 10)};
    hash_inserir(&tabela, 1, &no);

    hash_liberar(&tabela);
    VERIFICAR(tabela.baldes == NULL);
    VERIFICAR(tabela.capacidade == 0);
    VERIFICAR(tabela.quantidade == 0);
    hash_liberar(NULL);
}

int main(void) {
    printf("== Tabela hash ==\n");
    EXECUTAR(hash_inicializar_com_capacidade);
    EXECUTAR(hash_inicializar_invalido_retorna_false);
    EXECUTAR(hash_indice_fica_dentro_da_capacidade_e_e_deterministico);
    EXECUTAR(hash_inserir_e_buscar);
    EXECUTAR(hash_buscar_inexistente_retorna_null);
    EXECUTAR(hash_inserir_chave_duplicada_retorna_false);
    EXECUTAR(hash_inserir_com_parametros_invalidos_retorna_false);
    EXECUTAR(hash_chaves_que_colidem_sao_todas_encontradas);
    EXECUTAR(hash_remover_existente_e_inexistente);
    EXECUTAR(hash_redimensiona_ao_passar_do_fator_de_carga);
    EXECUTAR(hash_liberar_zera_a_tabela);
    return FINALIZAR();
}
