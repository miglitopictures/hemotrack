#include "teste_util.h"
#include "grafo.h"

static void montarMapa(Grafo *grafo) {
    grafo_inicializar(grafo, 4);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Olinda", 7);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Paulista", 17);
    grafo_adicionarConexaoBidirecional(grafo, "Olinda", "Paulista", 12);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Jaboatão dos Guararapes", 18);
    grafo_adicionarConexaoBidirecional(grafo, "Jaboatão dos Guararapes", "Vitória de Santo Antão", 40);
    grafo_adicionarConexaoBidirecional(grafo, "Vitória de Santo Antão", "Gravatá", 35);
    grafo_adicionarConexaoBidirecional(grafo, "Gravatá", "Caruaru", 50);
    grafo_adicionarConexaoBidirecional(grafo, "Caruaru", "Garanhuns", 100);
    grafo_adicionarConexaoBidirecional(grafo, "Caruaru", "Arcoverde", 125);
    grafo_adicionarConexaoBidirecional(grafo, "Arcoverde", "Serra Talhada", 165);
    grafo_adicionarConexaoBidirecional(grafo, "Serra Talhada", "Salgueiro", 100);
    grafo_adicionarConexaoBidirecional(grafo, "Salgueiro", "Petrolina", 190);
}

static void montarMapaCompleto(Grafo *grafo) {
    grafo_inicializar(grafo, 4);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Olinda", 7);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Paulista", 17);
    grafo_adicionarConexaoBidirecional(grafo, "Olinda", "Paulista", 12);
    grafo_adicionarConexaoBidirecional(grafo, "Paulista", "Igarassu", 13);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Jaboatão dos Guararapes", 18);
    grafo_adicionarConexaoBidirecional(grafo, "Jaboatão dos Guararapes", "Cabo de Santo Agostinho", 23);
    grafo_adicionarConexaoBidirecional(grafo, "Recife", "Camaragibe", 16);
    grafo_adicionarConexaoBidirecional(grafo, "Camaragibe", "São Lourenço da Mata", 7);
    grafo_adicionarConexaoBidirecional(grafo, "Jaboatão dos Guararapes", "Vitória de Santo Antão", 40);
    grafo_adicionarConexaoBidirecional(grafo, "São Lourenço da Mata", "Vitória de Santo Antão", 35);
    grafo_adicionarConexaoBidirecional(grafo, "Vitória de Santo Antão", "Gravatá", 35);
    grafo_adicionarConexaoBidirecional(grafo, "Gravatá", "Caruaru", 50);
    grafo_adicionarConexaoBidirecional(grafo, "Caruaru", "Garanhuns", 100);
    grafo_adicionarConexaoBidirecional(grafo, "Caruaru", "Arcoverde", 125);
    grafo_adicionarConexaoBidirecional(grafo, "Arcoverde", "Serra Talhada", 165);
    grafo_adicionarConexaoBidirecional(grafo, "Serra Talhada", "Salgueiro", 100);
    grafo_adicionarConexaoBidirecional(grafo, "Salgueiro", "Petrolina", 190);
}

static double distancia(const Grafo *grafo, const char *origem, const char *destino) {
    Caminho caminho = {0};
    double resultado = -1;
    if (grafo_dijkstra(grafo, origem, destino, &caminho)) {
        resultado = caminho.distancia;
    }
    caminho_liberar(&caminho);
    return resultado;
}

static int caminhoIgual(const Grafo *grafo, const Caminho *caminho, const char **nomes, int n) {
    if (caminho->quantidade != n) {
        return 0;
    }
    for (int i = 0; i < n; i++) {
        if (caminho->locais[i] != grafo_buscarLocal(grafo, nomes[i])) {
            return 0;
        }
    }
    return 1;
}

static void grafo_inicializado_fica_vazio(void) {
    Grafo grafo = {0};
    VERIFICAR(grafo_inicializar(&grafo, 4));
    VERIFICAR(grafo.quantidade == 0);
    VERIFICAR(grafo.capacidade == 4);
    VERIFICAR(grafo.vertices != NULL);
    grafo_liberar(&grafo);
}

static void grafo_inicializar_invalido_retorna_false(void) {
    Grafo grafo = {0};
    VERIFICAR(!grafo_inicializar(&grafo, 0));
    VERIFICAR(!grafo_inicializar(NULL, 4));
}

static void grafo_adicionar_local_retorna_indices_sequenciais(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);

    VERIFICAR(grafo_adicionarLocal(&grafo, "Recife") == 0);
    VERIFICAR(grafo_adicionarLocal(&grafo, "Olinda") == 1);
    VERIFICAR(grafo.quantidade == 2);
    VERIFICAR(grafo.quantidade == 2 && strcmp(grafo.vertices[1].nome, "Olinda") == 0);
    VERIFICAR(grafo.quantidade == 2 && grafo.vertices[1].arestas == NULL);

    grafo_liberar(&grafo);
}

static void grafo_adicionar_local_repetido_devolve_o_mesmo_indice(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);

    int primeiro = grafo_adicionarLocal(&grafo, "Recife");
    VERIFICAR(grafo_adicionarLocal(&grafo, "Recife") == primeiro);
    VERIFICAR(grafo.quantidade == 1);

    grafo_liberar(&grafo);
}

static void grafo_adicionar_local_invalido_retorna_menos_um(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);

    VERIFICAR(grafo_adicionarLocal(&grafo, NULL) == -1);
    VERIFICAR(grafo_adicionarLocal(&grafo, "") == -1);
    VERIFICAR(grafo_adicionarLocal(NULL, "Recife") == -1);
    VERIFICAR(grafo.quantidade == 0);

    grafo_liberar(&grafo);
}

static void grafo_cresce_alem_da_capacidade_inicial(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 2);
    const char *nomes[] = {"A", "B", "C", "D", "E"};

    for (int i = 0; i < 5; i++) {
        VERIFICAR(grafo_adicionarLocal(&grafo, nomes[i]) == i);
    }
    VERIFICAR(grafo.quantidade == 5);
    VERIFICAR(grafo.capacidade >= 5);
    for (int i = 0; i < 5; i++) {
        VERIFICAR(grafo_buscarLocal(&grafo, nomes[i]) == i);
    }

    grafo_liberar(&grafo);
}

static void grafo_buscar_local_inexistente_retorna_menos_um(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);

    VERIFICAR(grafo_buscarLocal(&grafo, "Fortaleza") == -1);
    VERIFICAR(grafo_buscarLocal(&grafo, NULL) == -1);
    VERIFICAR(grafo_buscarLocal(NULL, "Recife") == -1);

    grafo_liberar(&grafo);
}

static void grafo_conexao_registra_locais_novos(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);

    VERIFICAR(grafo_adicionarConexao(&grafo, "Recife", "Olinda", 7));
    VERIFICAR(grafo.quantidade == 2);
    VERIFICAR(grafo_buscarLocal(&grafo, "Recife") >= 0);
    VERIFICAR(grafo_buscarLocal(&grafo, "Olinda") >= 0);

    grafo_liberar(&grafo);
}

static void grafo_conexao_de_mao_unica(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);
    grafo_adicionarConexao(&grafo, "A", "B", 5);

    Caminho ida = {0};
    Caminho volta = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "A", "B", &ida));
    VERIFICAR(!grafo_dijkstra(&grafo, "B", "A", &volta));

    caminho_liberar(&ida);
    caminho_liberar(&volta);
    grafo_liberar(&grafo);
}

static void grafo_conexao_bidirecional_vale_nos_dois_sentidos(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);
    grafo_adicionarConexaoBidirecional(&grafo, "A", "B", 5);

    Caminho ida = {0};
    Caminho volta = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "A", "B", &ida));
    VERIFICAR(grafo_dijkstra(&grafo, "B", "A", &volta));
    VERIFICAR_DOUBLE(ida.distancia, 5.0);
    VERIFICAR_DOUBLE(volta.distancia, 5.0);

    caminho_liberar(&ida);
    caminho_liberar(&volta);
    grafo_liberar(&grafo);
}

static void grafo_rejeita_peso_invalido(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);

    VERIFICAR(!grafo_adicionarConexao(&grafo, "A", "B", -1));
    VERIFICAR(!grafo_adicionarConexao(&grafo, "A", "B", INFINITY));
    VERIFICAR(!grafo_adicionarConexao(&grafo, "A", "B", NAN));
    VERIFICAR(!grafo_adicionarConexaoBidirecional(&grafo, "A", "B", -5));
    VERIFICAR(!grafo_adicionarConexao(NULL, "A", "B", 1));
    VERIFICAR(grafo.quantidade == 0);

    grafo_liberar(&grafo);
}

static void dijkstra_entre_vizinhos_diretos(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);

    Caminho caminho = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "Recife", "Olinda", &caminho));
    VERIFICAR_DOUBLE(caminho.distancia, 7.0);
    const char *esperado[] = {"Recife", "Olinda"};
    VERIFICAR(caminhoIgual(&grafo, &caminho, esperado, 2));

    caminho_liberar(&caminho);
    grafo_liberar(&grafo);
}

static void dijkstra_prefere_caminho_indireto_mais_curto(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);
    grafo_adicionarConexaoBidirecional(&grafo, "A", "B", 10);
    grafo_adicionarConexaoBidirecional(&grafo, "A", "C", 3);
    grafo_adicionarConexaoBidirecional(&grafo, "C", "B", 4);

    Caminho caminho = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "A", "B", &caminho));
    VERIFICAR_DOUBLE(caminho.distancia, 7.0);
    const char *esperado[] = {"A", "C", "B"};
    VERIFICAR(caminhoIgual(&grafo, &caminho, esperado, 3));

    caminho_liberar(&caminho);
    grafo_liberar(&grafo);
}

static void dijkstra_independe_da_ordem_das_conexoes(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);
    grafo_adicionarConexaoBidirecional(&grafo, "A", "C", 3);
    grafo_adicionarConexaoBidirecional(&grafo, "A", "B", 10);
    grafo_adicionarConexaoBidirecional(&grafo, "C", "B", 4);

    Caminho caminho = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "A", "B", &caminho));
    VERIFICAR_DOUBLE(caminho.distancia, 7.0);
    const char *esperado[] = {"A", "C", "B"};
    VERIFICAR(caminhoIgual(&grafo, &caminho, esperado, 3));

    caminho_liberar(&caminho);
    grafo_liberar(&grafo);
}

static void dijkstra_prefere_ligacao_direta_quando_mais_curta(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);

    Caminho caminho = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "Recife", "Paulista", &caminho));
    VERIFICAR_DOUBLE(caminho.distancia, 17.0);
    const char *esperado[] = {"Recife", "Paulista"};
    VERIFICAR(caminhoIgual(&grafo, &caminho, esperado, 2));

    caminho_liberar(&caminho);
    grafo_liberar(&grafo);
}

static void dijkstra_recife_ate_petrolina(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);

    Caminho caminho = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "Recife", "Petrolina", &caminho));
    VERIFICAR_DOUBLE(caminho.distancia, 723.0);
    const char *esperado[] = {"Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão",
                              "Gravatá", "Caruaru", "Arcoverde", "Serra Talhada", "Salgueiro",
                              "Petrolina"};
    VERIFICAR(caminhoIgual(&grafo, &caminho, esperado, 9));

    caminho_liberar(&caminho);
    grafo_liberar(&grafo);
}

static void dijkstra_origem_igual_ao_destino(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);

    Caminho caminho = {0};
    VERIFICAR(grafo_dijkstra(&grafo, "Caruaru", "Caruaru", &caminho));
    VERIFICAR_DOUBLE(caminho.distancia, 0.0);
    const char *esperado[] = {"Caruaru"};
    VERIFICAR(caminhoIgual(&grafo, &caminho, esperado, 1));

    caminho_liberar(&caminho);
    grafo_liberar(&grafo);
}

static void dijkstra_sem_ligacao_retorna_false(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    grafo_adicionarLocal(&grafo, "Fernando de Noronha");

    Caminho caminho = {0};
    VERIFICAR(!grafo_dijkstra(&grafo, "Recife", "Fernando de Noronha", &caminho));
    VERIFICAR(caminho.locais == NULL);
    VERIFICAR(caminho.quantidade == 0);

    grafo_liberar(&grafo);
}

static void dijkstra_local_inexistente_ou_parametros_null_retorna_false(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    Caminho caminho = {0};

    VERIFICAR(!grafo_dijkstra(&grafo, "Recife", "Fortaleza", &caminho));
    VERIFICAR(!grafo_dijkstra(&grafo, "Fortaleza", "Recife", &caminho));
    VERIFICAR(!grafo_dijkstra(NULL, "Recife", "Olinda", &caminho));
    VERIFICAR(!grafo_dijkstra(&grafo, NULL, "Olinda", &caminho));
    VERIFICAR(!grafo_dijkstra(&grafo, "Recife", "Olinda", NULL));

    grafo_liberar(&grafo);
}

static void mapa_de_pernambuco_tem_as_mesmas_distancias_do_java(void) {
    Grafo grafo = {0};
    montarMapaCompleto(&grafo);

    VERIFICAR(grafo.quantidade == 16);
    VERIFICAR_DOUBLE(distancia(&grafo, "Recife", "Petrolina"), 723.0);
    VERIFICAR_DOUBLE(distancia(&grafo, "Recife", "Caruaru"), 143.0);
    VERIFICAR_DOUBLE(distancia(&grafo, "Olinda", "Igarassu"), 25.0);
    VERIFICAR_DOUBLE(distancia(&grafo, "Cabo de Santo Agostinho", "Garanhuns"), 248.0);
    VERIFICAR_DOUBLE(distancia(&grafo, "Camaragibe", "Gravatá"), 77.0);
    VERIFICAR_DOUBLE(distancia(&grafo, "Petrolina", "Recife"), 723.0);

    grafo_liberar(&grafo);
}

static void caminho_liberar_zera_e_aceita_null(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    Caminho caminho = {0};
    grafo_dijkstra(&grafo, "Recife", "Caruaru", &caminho);

    caminho_liberar(&caminho);
    VERIFICAR(caminho.locais == NULL);
    VERIFICAR(caminho.quantidade == 0);
    caminho_liberar(NULL);

    grafo_liberar(&grafo);
}

static void grafo_liberar_zera_e_permite_reuso(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);

    grafo_liberar(&grafo);
    VERIFICAR(grafo.vertices == NULL);
    VERIFICAR(grafo.quantidade == 0);
    VERIFICAR(grafo.capacidade == 0);
    grafo_liberar(NULL);

    VERIFICAR(grafo_inicializar(&grafo, 2));
    VERIFICAR(grafo_adicionarConexao(&grafo, "X", "Y", 1));
    grafo_liberar(&grafo);
}

int main(void) {
    printf("== Grafo de transporte e Dijkstra ==\n");
    EXECUTAR(grafo_inicializado_fica_vazio);
    EXECUTAR(grafo_inicializar_invalido_retorna_false);
    EXECUTAR(grafo_adicionar_local_retorna_indices_sequenciais);
    EXECUTAR(grafo_adicionar_local_repetido_devolve_o_mesmo_indice);
    EXECUTAR(grafo_adicionar_local_invalido_retorna_menos_um);
    EXECUTAR(grafo_cresce_alem_da_capacidade_inicial);
    EXECUTAR(grafo_buscar_local_inexistente_retorna_menos_um);
    EXECUTAR(grafo_conexao_registra_locais_novos);
    EXECUTAR(grafo_conexao_de_mao_unica);
    EXECUTAR(grafo_conexao_bidirecional_vale_nos_dois_sentidos);
    EXECUTAR(grafo_rejeita_peso_invalido);
    EXECUTAR(dijkstra_entre_vizinhos_diretos);
    EXECUTAR(dijkstra_prefere_caminho_indireto_mais_curto);
    EXECUTAR(dijkstra_independe_da_ordem_das_conexoes);
    EXECUTAR(dijkstra_prefere_ligacao_direta_quando_mais_curta);
    EXECUTAR(dijkstra_recife_ate_petrolina);
    EXECUTAR(dijkstra_origem_igual_ao_destino);
    EXECUTAR(dijkstra_sem_ligacao_retorna_false);
    EXECUTAR(dijkstra_local_inexistente_ou_parametros_null_retorna_false);
    EXECUTAR(mapa_de_pernambuco_tem_as_mesmas_distancias_do_java);
    EXECUTAR(caminho_liberar_zera_e_aceita_null);
    EXECUTAR(grafo_liberar_zera_e_permite_reuso);
    return FINALIZAR();
}