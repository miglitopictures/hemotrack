#include "teste_util.h"
#include "historico.h"

static Operacao criarOperacao(TipoOperacao tipo, long long bolsaId, int validade) {
    Operacao op = {0};
    op.tipo = tipo;
    op.bolsa = criarBolsa(bolsaId, validade);
    op.requisicao_id = 0;
    return op;
}

static void pilha_inicializada_fica_vazia(void) {
    Pilha pilha = {(NoPilha *) &pilha, 99};
    pilha_inicializar(&pilha);
    VERIFICAR(pilha.topo == NULL);
    VERIFICAR(pilha.quantidade == 0);
    pilha_inicializar(NULL);
}

static void pilha_empilhar_atualiza_o_topo(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);

    VERIFICAR(pilha_empilhar(&pilha, criarOperacao(OP_ENTRADA, 1, 10)));
    VERIFICAR(pilha.quantidade == 1);
    VERIFICAR(pilha.topo != NULL && pilha.topo->op.bolsa.id == 1);
    VERIFICAR(pilha.topo != NULL && pilha.topo->abaixo == NULL);

    VERIFICAR(pilha_empilhar(&pilha, criarOperacao(OP_SAIDA, 2, 20)));
    VERIFICAR(pilha.quantidade == 2);
    VERIFICAR(pilha.topo != NULL && pilha.topo->op.bolsa.id == 2);
    VERIFICAR(pilha.topo != NULL && pilha.topo->abaixo != NULL && pilha.topo->abaixo->op.bolsa.id == 1);

    pilha_liberar(&pilha);
}

static void pilha_desempilha_na_ordem_inversa(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    for (long long id = 1; id <= 3; id++) {
        pilha_empilhar(&pilha, criarOperacao(OP_ENTRADA, id, 10));
    }

    Operacao op = {0};
    for (long long id = 3; id >= 1; id--) {
        VERIFICAR(pilha_desempilhar(&pilha, &op));
        VERIFICAR(op.bolsa.id == id);
    }
    VERIFICAR(pilha.topo == NULL);
    VERIFICAR(pilha.quantidade == 0);

    pilha_liberar(&pilha);
}

static void pilha_topo_nao_remove(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    pilha_empilhar(&pilha, criarOperacao(OP_ALOCACAO, 7, 10));

    Operacao op = {0};
    VERIFICAR(pilha_topo(&pilha, &op));
    VERIFICAR(op.tipo == OP_ALOCACAO);
    VERIFICAR(op.bolsa.id == 7);
    VERIFICAR(pilha.quantidade == 1);

    pilha_liberar(&pilha);
}

static void pilha_guarda_copia_da_operacao(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    Operacao original = criarOperacao(OP_ALOCACAO, 7, 10);
    original.requisicao_id = 5001;
    pilha_empilhar(&pilha, original);
    original.bolsa.id = 99;

    Operacao op = {0};
    VERIFICAR(pilha_topo(&pilha, &op));
    VERIFICAR(op.bolsa.id == 7);
    VERIFICAR(op.requisicao_id == 5001);

    pilha_liberar(&pilha);
}

static void pilha_vazia_retorna_false(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    Operacao op = criarOperacao(OP_SAIDA, 42, 10);

    VERIFICAR(!pilha_topo(&pilha, &op));
    VERIFICAR(!pilha_desempilhar(&pilha, &op));
    VERIFICAR(op.bolsa.id == 42);
    VERIFICAR(pilha.quantidade == 0);
}

static void pilha_parametros_null_retornam_false(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    pilha_empilhar(&pilha, criarOperacao(OP_ENTRADA, 1, 10));
    Operacao op = criarOperacao(OP_SAIDA, 2, 10);

    VERIFICAR(!pilha_empilhar(NULL, op));
    VERIFICAR(!pilha_topo(NULL, &op));
    VERIFICAR(!pilha_topo(&pilha, NULL));
    VERIFICAR(!pilha_desempilhar(NULL, &op));
    VERIFICAR(!pilha_desempilhar(&pilha, NULL));
    VERIFICAR(pilha.quantidade == 1);

    pilha_liberar(&pilha);
}

static void pilha_liberar_esvazia_e_permite_reuso(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    for (long long id = 1; id <= 5; id++) {
        pilha_empilhar(&pilha, criarOperacao(OP_ENTRADA, id, 10));
    }

    pilha_liberar(&pilha);
    VERIFICAR(pilha.topo == NULL);
    VERIFICAR(pilha.quantidade == 0);
    pilha_liberar(NULL);

    VERIFICAR(pilha_empilhar(&pilha, criarOperacao(OP_SAIDA, 9, 10)));
    VERIFICAR(pilha.quantidade == 1);
    pilha_liberar(&pilha);
}

static void pilha_com_muitas_operacoes(void) {
    Pilha pilha = {0};
    pilha_inicializar(&pilha);
    bool empilhouTodas = true;
    for (long long id = 1; id <= 1000; id++) {
        if (!pilha_empilhar(&pilha, criarOperacao(OP_ENTRADA, id, 10))) {
            empilhouTodas = false;
        }
    }
    VERIFICAR(empilhouTodas);
    VERIFICAR(pilha.quantidade == 1000);

    Operacao op = {0};
    bool emOrdem = true;
    for (long long id = 1000; id >= 1; id--) {
        if (!pilha_desempilhar(&pilha, &op) || op.bolsa.id != id) {
            emOrdem = false;
        }
    }
    VERIFICAR(emOrdem);
    VERIFICAR(pilha.quantidade == 0);

    pilha_liberar(&pilha);
}

static void desfazer_entrada_remove_bolsa_da_lista_e_do_indice(void) {
    Estoque estoque = {0};
    Pilha pilha = {0};
    estoque_inicializar(&estoque, 8);
    pilha_inicializar(&pilha);

    Bolsa bolsa = criarBolsa(1, 10);
    estoque_inserir(&estoque, bolsa);
    pilha_empilhar(&pilha, (Operacao) {.tipo = OP_ENTRADA, .bolsa = bolsa});

    VERIFICAR(historico_desfazer(&pilha, &estoque));
    VERIFICAR(estoque.lista.quantidade == 0);
    VERIFICAR(estoque.indice.quantidade == 0);
    VERIFICAR(pilha.quantidade == 0);

    estoque_liberar(&estoque);
    pilha_liberar(&pilha);
}

static void desfazer_saida_devolve_bolsa_na_posicao_fefo(void) {
    Estoque estoque = {0};
    Pilha pilha = {0};
    estoque_inicializar(&estoque, 8);
    pilha_inicializar(&pilha);
    estoque_inserir(&estoque, criarBolsa(1, 10));
    estoque_inserir(&estoque, criarBolsa(2, 20));
    estoque_inserir(&estoque, criarBolsa(3, 30));

    Bolsa retirada = {0};
    estoque_remover(&estoque, 2, &retirada);
    pilha_empilhar(&pilha, (Operacao) {.tipo = OP_SAIDA, .bolsa = retirada});

    VERIFICAR(historico_desfazer(&pilha, &estoque));
    VERIFICAR(estoque.lista.quantidade == 3);
    VERIFICAR(estoque.indice.quantidade == 3);
    VERIFICAR(estoque.lista.inicio != NULL && estoque.lista.inicio->proximo != NULL &&
              estoque.lista.inicio->proximo->dados.id == 2);
    VERIFICAR(estoque.lista.inicio != NULL &&
              hash_buscar(&estoque.indice, 2) == estoque.lista.inicio->proximo);
    VERIFICAR(pilha.quantidade == 0);

    estoque_liberar(&estoque);
    pilha_liberar(&pilha);
}

static void desfazer_alocacao_devolve_bolsa_ao_estoque(void) {
    Estoque estoque = {0};
    Pilha pilha = {0};
    estoque_inicializar(&estoque, 8);
    pilha_inicializar(&pilha);
    estoque_inserir(&estoque, criarBolsa(1, 10));
    estoque_inserir(&estoque, criarBolsa(2, 30));

    Bolsa alocada = {0};
    estoque_remover(&estoque, 1, &alocada);
    pilha_empilhar(&pilha, (Operacao) {.tipo = OP_ALOCACAO, .bolsa = alocada, .requisicao_id = 5001});

    VERIFICAR(historico_desfazer(&pilha, &estoque));
    VERIFICAR(estoque.lista.quantidade == 2);
    VERIFICAR(estoque.lista.inicio != NULL && estoque.lista.inicio->dados.id == 1);
    VERIFICAR(hash_buscar(&estoque.indice, 1) != NULL);
    VERIFICAR(pilha.quantidade == 0);

    estoque_liberar(&estoque);
    pilha_liberar(&pilha);
}

static void desfazer_varias_vezes_volta_ao_estado_inicial(void) {
    Estoque estoque = {0};
    Pilha pilha = {0};
    estoque_inicializar(&estoque, 8);
    pilha_inicializar(&pilha);

    for (long long id = 1; id <= 3; id++) {
        Bolsa bolsa = criarBolsa(id, (int) (id * 10));
        estoque_inserir(&estoque, bolsa);
        pilha_empilhar(&pilha, (Operacao) {.tipo = OP_ENTRADA, .bolsa = bolsa});
    }

    Bolsa encontrada = {0};
    VERIFICAR(historico_desfazer(&pilha, &estoque));
    VERIFICAR(estoque.lista.quantidade == 2);
    VERIFICAR(!estoque_buscarPorId(&estoque, 3, &encontrada));
    VERIFICAR(estoque_buscarPorId(&estoque, 2, &encontrada));

    VERIFICAR(historico_desfazer(&pilha, &estoque));
    VERIFICAR(historico_desfazer(&pilha, &estoque));
    VERIFICAR(estoque.lista.quantidade == 0);
    VERIFICAR(estoque.indice.quantidade == 0);
    VERIFICAR(!historico_desfazer(&pilha, &estoque));

    estoque_liberar(&estoque);
    pilha_liberar(&pilha);
}

static void desfazer_que_falha_mantem_a_operacao_na_pilha(void) {
    Estoque estoque = {0};
    Pilha pilha = {0};
    estoque_inicializar(&estoque, 8);
    pilha_inicializar(&pilha);
    estoque_inserir(&estoque, criarBolsa(1, 10));

    pilha_empilhar(&pilha, (Operacao) {.tipo = OP_SAIDA, .bolsa = criarBolsa(1, 10)});
    VERIFICAR(!historico_desfazer(&pilha, &estoque));
    VERIFICAR(pilha.quantidade == 1);
    VERIFICAR(estoque.lista.quantidade == 1);

    pilha_liberar(&pilha);
    pilha_empilhar(&pilha, (Operacao) {.tipo = OP_ENTRADA, .bolsa = criarBolsa(7, 10)});
    VERIFICAR(!historico_desfazer(&pilha, &estoque));
    VERIFICAR(pilha.quantidade == 1);
    VERIFICAR(estoque.lista.quantidade == 1);

    estoque_liberar(&estoque);
    pilha_liberar(&pilha);
}

static void desfazer_com_pilha_vazia_ou_null_retorna_false(void) {
    Estoque estoque = {0};
    Pilha pilha = {0};
    estoque_inicializar(&estoque, 8);
    pilha_inicializar(&pilha);

    VERIFICAR(!historico_desfazer(&pilha, &estoque));
    VERIFICAR(!historico_desfazer(NULL, &estoque));
    VERIFICAR(!historico_desfazer(&pilha, NULL));

    estoque_liberar(&estoque);
}

int main(void) {
    printf("== Historico de operacoes (pilha) ==\n");
    EXECUTAR(pilha_inicializada_fica_vazia);
    EXECUTAR(pilha_empilhar_atualiza_o_topo);
    EXECUTAR(pilha_desempilha_na_ordem_inversa);
    EXECUTAR(pilha_topo_nao_remove);
    EXECUTAR(pilha_guarda_copia_da_operacao);
    EXECUTAR(pilha_vazia_retorna_false);
    EXECUTAR(pilha_parametros_null_retornam_false);
    EXECUTAR(pilha_liberar_esvazia_e_permite_reuso);
    EXECUTAR(pilha_com_muitas_operacoes);
    EXECUTAR(desfazer_entrada_remove_bolsa_da_lista_e_do_indice);
    EXECUTAR(desfazer_saida_devolve_bolsa_na_posicao_fefo);
    EXECUTAR(desfazer_alocacao_devolve_bolsa_ao_estoque);
    EXECUTAR(desfazer_varias_vezes_volta_ao_estado_inicial);
    EXECUTAR(desfazer_que_falha_mantem_a_operacao_na_pilha);
    EXECUTAR(desfazer_com_pilha_vazia_ou_null_retorna_false);
    return FINALIZAR();
}