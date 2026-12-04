#include "teste_util.h"
#include "alocacao.h"

#define HEMOCENTRO_RECIFE 1
#define HEMOCENTRO_ISOLADO 2
#define HOSPITAL_CARUARU 20
#define HOSPITAL_OLINDA 30
#define HOSPITAL_FORA_DO_MAPA 40

typedef struct {
    FilaRequisicoes fila;
    Estoque estoque;
    Pilha historico;
    Grafo grafo;
    Instituicao instituicoes[5];
    Alocacao alocacao;
} Cenario;

static void montarCenario(Cenario *c) {
    memset(c, 0, sizeof(*c));
    inicializarFila(&c->fila);
    estoque_inicializar(&c->estoque, 8);
    pilha_inicializar(&c->historico);

    grafo_inicializar(&c->grafo, 8);
    grafo_adicionarConexaoBidirecional(&c->grafo, "Recife", "Olinda", 7);
    grafo_adicionarConexaoBidirecional(&c->grafo, "Recife", "Jaboatão dos Guararapes", 18);
    grafo_adicionarConexaoBidirecional(&c->grafo, "Jaboatão dos Guararapes", "Vitória de Santo Antão", 40);
    grafo_adicionarConexaoBidirecional(&c->grafo, "Vitória de Santo Antão", "Gravatá", 35);
    grafo_adicionarConexaoBidirecional(&c->grafo, "Gravatá", "Caruaru", 50);
    grafo_adicionarLocal(&c->grafo, "Fernando de Noronha");

    definirInstituicao(&c->instituicoes[0], HEMOCENTRO_RECIFE, "Recife");
    definirInstituicao(&c->instituicoes[1], HEMOCENTRO_ISOLADO, "Fernando de Noronha");
    definirInstituicao(&c->instituicoes[2], HOSPITAL_CARUARU, "Caruaru");
    definirInstituicao(&c->instituicoes[3], HOSPITAL_OLINDA, "Olinda");
    definirInstituicao(&c->instituicoes[4], HOSPITAL_FORA_DO_MAPA, "Fortaleza");
}

static void desmontarCenario(Cenario *c) {
    alocacao_liberar(&c->alocacao);
    liberarFila(&c->fila);
    estoque_liberar(&c->estoque);
    pilha_liberar(&c->historico);
    grafo_liberar(&c->grafo);
}

static StatusAlocacao alocar(Cenario *c) {
    return alocarProximaRequisicao(&c->fila, &c->estoque, &c->historico, &c->grafo, c->instituicoes, 5,
                                   &c->alocacao);
}

static void adicionarBolsa(Cenario *c, long long id, int validade, TipoABO abo, FatorRh rh,
                           const char *componente) {
    estoque_inserir(&c->estoque, criarBolsaCompleta(id, validade, abo, rh, componente, HEMOCENTRO_RECIFE));
}

static void adicionarPedido(Cenario *c, long long id, long long hospital, TipoABO abo, FatorRh rh) {
    enfileirarRequisicao(&c->fila, criarRequisicaoCompleta(id, hospital, abo, rh, "HEMACIAS"));
}

static void aloca_a_compativel_de_menor_validade(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 20, ABO_A, RH_POSITIVO, "HEMACIAS");
    adicionarBolsa(&c, 2, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarBolsa(&c, 3, 10, ABO_A, RH_POSITIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_A, RH_POSITIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.bolsa.id == 2);
    VERIFICAR(c.alocacao.requisicao.id == 5001);

    desmontarCenario(&c);
}

static void nunca_aloca_incompativel_mesmo_vencendo_antes(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 3, ABO_B, RH_POSITIVO, "HEMACIAS");
    adicionarBolsa(&c, 2, 4, ABO_A, RH_POSITIVO, "HEMACIAS");
    adicionarBolsa(&c, 3, 10, ABO_A, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_A, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.bolsa.id == 3);

    desmontarCenario(&c);
}

static void respeita_o_componente_pedido(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 2, ABO_A, RH_POSITIVO, "PLASMA");
    adicionarBolsa(&c, 2, 9, ABO_A, RH_POSITIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_A, RH_POSITIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.bolsa.id == 2);

    desmontarCenario(&c);
}

static void ignora_bolsa_em_transito(void) {
    Cenario c;
    montarCenario(&c);
    Bolsa emTransito = criarBolsaCompleta(1, 2, ABO_O, RH_NEGATIVO, "HEMACIAS", HEMOCENTRO_RECIFE);
    emTransito.em_transito = true;
    estoque_inserir(&c.estoque, emTransito);
    adicionarBolsa(&c, 2, 9, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.bolsa.id == 2);

    desmontarCenario(&c);
}

static void bolsa_alocada_sai_da_lista_e_do_indice(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarBolsa(&c, 2, 9, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);

    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.estoque.indice.quantidade == 1);
    VERIFICAR(hash_buscar(&c.estoque.indice, 1) == NULL);
    VERIFICAR(c.estoque.lista.inicio != NULL && c.estoque.lista.inicio->dados.id == 2);

    desmontarCenario(&c);
}

static void registra_a_alocacao_no_historico(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);

    Operacao op = {0};
    VERIFICAR(pilha_topo(&c.historico, &op));
    VERIFICAR(op.tipo == OP_ALOCACAO);
    VERIFICAR(op.bolsa.id == 1);
    VERIFICAR(op.requisicao_id == 5001);
    VERIFICAR(c.historico.quantidade == 1);

    desmontarCenario(&c);
}

static void requisicao_atendida_sai_da_fila(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);
    adicionarPedido(&c, 5002, HOSPITAL_OLINDA, ABO_A, RH_POSITIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);

    VERIFICAR(c.fila.quantidade == 1);
    VERIFICAR(c.fila.inicio != NULL && c.fila.inicio->dados.id == 5002);

    desmontarCenario(&c);
}

static void calcula_o_caminho_ate_o_hospital(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR_DOUBLE(c.alocacao.caminho.distancia, 143.0);
    VERIFICAR(c.alocacao.caminho.quantidade == 5);
    VERIFICAR(c.alocacao.caminho.quantidade > 0 &&
              c.alocacao.caminho.locais[0] == grafo_buscarLocal(&c.grafo, "Recife"));
    VERIFICAR(c.alocacao.caminho.quantidade > 0 &&
              c.alocacao.caminho.locais[c.alocacao.caminho.quantidade - 1] ==
                  grafo_buscarLocal(&c.grafo, "Caruaru"));

    desmontarCenario(&c);
}

static void atende_os_pedidos_na_ordem_da_fila(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarBolsa(&c, 2, 9, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_OLINDA, ABO_O, RH_NEGATIVO);
    adicionarPedido(&c, 5002, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.requisicao.id == 5001);
    VERIFICAR(c.alocacao.bolsa.id == 1);
    VERIFICAR_DOUBLE(c.alocacao.caminho.distancia, 7.0);
    alocacao_liberar(&c.alocacao);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.requisicao.id == 5002);
    VERIFICAR(c.alocacao.bolsa.id == 2);
    VERIFICAR(c.historico.quantidade == 2);
    VERIFICAR(c.fila.quantidade == 0);

    desmontarCenario(&c);
}

static void sem_bolsa_compativel_nao_altera_nada(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_A, RH_POSITIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);
    c.alocacao.bolsa.id = 99;
    c.alocacao.caminho.quantidade = 7;

    VERIFICAR(alocar(&c) == ALOCACAO_SEM_COMPATIVEL);
    VERIFICAR(c.alocacao.bolsa.id == 0);
    VERIFICAR(c.alocacao.caminho.quantidade == 0);
    VERIFICAR(c.fila.quantidade == 1);
    VERIFICAR(c.fila.inicio != NULL && c.fila.inicio->dados.id == 5001);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.estoque.indice.quantidade == 1);
    VERIFICAR(c.historico.quantidade == 0);
    VERIFICAR(c.alocacao.caminho.locais == NULL);

    desmontarCenario(&c);
}

static void estoque_vazio_retorna_sem_compativel(void) {
    Cenario c;
    montarCenario(&c);
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_SEM_COMPATIVEL);
    VERIFICAR(c.fila.quantidade == 1);

    desmontarCenario(&c);
}

static void fila_vazia_retorna_status_proprio(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");

    VERIFICAR(alocar(&c) == ALOCACAO_FILA_VAZIA);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.historico.quantidade == 0);

    desmontarCenario(&c);
}

static void hospital_fora_do_mapa_nao_altera_nada(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_FORA_DO_MAPA, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_SEM_ROTA);
    VERIFICAR(c.fila.quantidade == 1);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.historico.quantidade == 0);

    desmontarCenario(&c);
}

static void hospital_sem_cadastro_nao_altera_nada(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, 999, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_SEM_ROTA);
    VERIFICAR(c.fila.quantidade == 1);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.historico.quantidade == 0);

    desmontarCenario(&c);
}

static void hemocentro_sem_ligacao_com_o_hospital_nao_altera_nada(void) {
    Cenario c;
    montarCenario(&c);
    estoque_inserir(&c.estoque, criarBolsaCompleta(1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS", HEMOCENTRO_ISOLADO));
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_SEM_ROTA);
    VERIFICAR(c.fila.quantidade == 1);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.historico.quantidade == 0);

    desmontarCenario(&c);
}

static void pula_compativel_sem_rota_e_usa_a_proxima(void) {
    Cenario c;
    montarCenario(&c);
    estoque_inserir(&c.estoque, criarBolsaCompleta(1, 2, ABO_O, RH_NEGATIVO, "HEMACIAS", HEMOCENTRO_ISOLADO));
    adicionarBolsa(&c, 2, 9, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.bolsa.id == 2);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.estoque.lista.inicio != NULL && c.estoque.lista.inicio->dados.id == 1);

    desmontarCenario(&c);
}

static void desfazer_alocacao_devolve_a_bolsa(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarBolsa(&c, 2, 9, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(historico_desfazer(&c.historico, &c.estoque));

    VERIFICAR(c.estoque.lista.quantidade == 2);
    VERIFICAR(c.estoque.lista.inicio != NULL && c.estoque.lista.inicio->dados.id == 1);
    VERIFICAR(c.estoque.lista.inicio != NULL && hash_buscar(&c.estoque.indice, 1) == c.estoque.lista.inicio);
    VERIFICAR(c.historico.quantidade == 0);

    desmontarCenario(&c);
}

static void parametros_null_retornam_erro(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocarProximaRequisicao(NULL, &c.estoque, &c.historico, &c.grafo, c.instituicoes, 5,
                                      &c.alocacao) == ALOCACAO_ERRO);
    VERIFICAR(alocarProximaRequisicao(&c.fila, NULL, &c.historico, &c.grafo, c.instituicoes, 5,
                                      &c.alocacao) == ALOCACAO_ERRO);
    VERIFICAR(alocarProximaRequisicao(&c.fila, &c.estoque, NULL, &c.grafo, c.instituicoes, 5,
                                      &c.alocacao) == ALOCACAO_ERRO);
    VERIFICAR(alocarProximaRequisicao(&c.fila, &c.estoque, &c.historico, NULL, c.instituicoes, 5,
                                      &c.alocacao) == ALOCACAO_ERRO);
    VERIFICAR(alocarProximaRequisicao(&c.fila, &c.estoque, &c.historico, &c.grafo, NULL, 5,
                                      &c.alocacao) == ALOCACAO_ERRO);
    VERIFICAR(alocarProximaRequisicao(&c.fila, &c.estoque, &c.historico, &c.grafo, c.instituicoes, 5,
                                      NULL) == ALOCACAO_ERRO);
    VERIFICAR(c.fila.quantidade == 1);
    VERIFICAR(c.estoque.lista.quantidade == 1);
    VERIFICAR(c.historico.quantidade == 0);

    desmontarCenario(&c);
}

static void alocacao_liberar_zera_o_caminho(void) {
    Cenario c;
    montarCenario(&c);
    adicionarBolsa(&c, 1, 5, ABO_O, RH_NEGATIVO, "HEMACIAS");
    adicionarPedido(&c, 5001, HOSPITAL_CARUARU, ABO_O, RH_NEGATIVO);

    VERIFICAR(alocar(&c) == ALOCACAO_OK);
    VERIFICAR(c.alocacao.caminho.locais != NULL);
    alocacao_liberar(&c.alocacao);
    VERIFICAR(c.alocacao.caminho.locais == NULL);
    VERIFICAR(c.alocacao.caminho.quantidade == 0);
    alocacao_liberar(NULL);

    desmontarCenario(&c);
}

int main(void) {
    printf("== Alocacao integrada ==\n");
    EXECUTAR(aloca_a_compativel_de_menor_validade);
    EXECUTAR(nunca_aloca_incompativel_mesmo_vencendo_antes);
    EXECUTAR(respeita_o_componente_pedido);
    EXECUTAR(ignora_bolsa_em_transito);
    EXECUTAR(bolsa_alocada_sai_da_lista_e_do_indice);
    EXECUTAR(registra_a_alocacao_no_historico);
    EXECUTAR(requisicao_atendida_sai_da_fila);
    EXECUTAR(calcula_o_caminho_ate_o_hospital);
    EXECUTAR(atende_os_pedidos_na_ordem_da_fila);
    EXECUTAR(sem_bolsa_compativel_nao_altera_nada);
    EXECUTAR(estoque_vazio_retorna_sem_compativel);
    EXECUTAR(fila_vazia_retorna_status_proprio);
    EXECUTAR(hospital_fora_do_mapa_nao_altera_nada);
    EXECUTAR(hospital_sem_cadastro_nao_altera_nada);
    EXECUTAR(hemocentro_sem_ligacao_com_o_hospital_nao_altera_nada);
    EXECUTAR(pula_compativel_sem_rota_e_usa_a_proxima);
    EXECUTAR(desfazer_alocacao_devolve_a_bolsa);
    EXECUTAR(parametros_null_retornam_erro);
    EXECUTAR(alocacao_liberar_zera_o_caminho);
    return FINALIZAR();
}