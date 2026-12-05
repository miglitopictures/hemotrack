#include "teste_util.h"
#include "rota.h"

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
}

static int sequenciaIgual(const Grafo *grafo, const int *indices, int quantidade, const char **nomes, int n) {
    if (quantidade != n) {
        return 0;
    }
    for (int i = 0; i < n; i++) {
        if (indices[i] != grafo_buscarLocal(grafo, nomes[i])) {
            return 0;
        }
    }
    return 1;
}

static void rota_com_um_destino_e_o_caminho_minimo(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Caruaru"};

    Rota rota = {0};
    VERIFICAR(rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 1, &rota));
    VERIFICAR_DOUBLE(rota.distancia, 143.0);

    const char *ordem[] = {"Caruaru"};
    VERIFICAR(sequenciaIgual(&grafo, rota.ordem, rota.quantidade, ordem, 1));

    const char *caminho[] = {"Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão", "Gravatá",
                             "Caruaru"};
    VERIFICAR(sequenciaIgual(&grafo, rota.caminho, rota.tamanhoCaminho, caminho, 5));

    rota_liberar(&rota);
    grafo_liberar(&grafo);
}

static void rota_visita_sempre_o_mais_proximo(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Caruaru", "Olinda", "Garanhuns"};

    Rota rota = {0};
    VERIFICAR(rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 3, &rota));

    const char *ordem[] = {"Olinda", "Caruaru", "Garanhuns"};
    VERIFICAR(sequenciaIgual(&grafo, rota.ordem, rota.quantidade, ordem, 3));
    VERIFICAR_DOUBLE(rota.distancia, 257.0);

    rota_liberar(&rota);
    grafo_liberar(&grafo);
}

static void rota_concatena_os_trechos_sem_repetir_juncoes(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Caruaru", "Olinda", "Garanhuns"};

    Rota rota = {0};
    rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 3, &rota);

    const char *caminho[] = {"Recife", "Olinda", "Recife", "Jaboatão dos Guararapes",
                             "Vitória de Santo Antão", "Gravatá", "Caruaru", "Garanhuns"};
    VERIFICAR(sequenciaIgual(&grafo, rota.caminho, rota.tamanhoCaminho, caminho, 8));

    rota_liberar(&rota);
    grafo_liberar(&grafo);
}

static void rota_usa_distancia_do_grafo_e_nao_ordem_da_lista(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Paulista", "Olinda"};

    Rota rota = {0};
    VERIFICAR(rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 2, &rota));

    const char *ordem[] = {"Olinda", "Paulista"};
    VERIFICAR(sequenciaIgual(&grafo, rota.ordem, rota.quantidade, ordem, 2));
    VERIFICAR_DOUBLE(rota.distancia, 19.0);

    rota_liberar(&rota);
    grafo_liberar(&grafo);
}

static void rota_empate_escolhe_o_primeiro_da_lista(void) {
    Grafo grafo = {0};
    grafo_inicializar(&grafo, 4);
    grafo_adicionarConexaoBidirecional(&grafo, "Origem", "A", 5);
    grafo_adicionarConexaoBidirecional(&grafo, "Origem", "B", 5);
    const char *destinos[] = {"B", "A"};

    Rota rota = {0};
    VERIFICAR(rota_vizinhoMaisProximo(&grafo, "Origem", destinos, 2, &rota));
    VERIFICAR(rota.quantidade == 2);
    VERIFICAR(rota.quantidade >= 1 && rota.ordem[0] == grafo_buscarLocal(&grafo, "B"));
    VERIFICAR_DOUBLE(rota.distancia, 15.0);

    rota_liberar(&rota);
    grafo_liberar(&grafo);
}

static void rota_destino_igual_a_origem(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Recife"};

    Rota rota = {0};
    VERIFICAR(rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 1, &rota));
    VERIFICAR_DOUBLE(rota.distancia, 0.0);
    VERIFICAR(rota.tamanhoCaminho == 1);

    rota_liberar(&rota);
    grafo_liberar(&grafo);
}

static void rota_destino_inalcancavel_retorna_false(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    grafo_adicionarLocal(&grafo, "Fernando de Noronha");
    const char *destinos[] = {"Olinda", "Fernando de Noronha"};

    Rota rota = {0};
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 2, &rota));
    VERIFICAR(rota.ordem == NULL);
    VERIFICAR(rota.caminho == NULL);

    grafo_liberar(&grafo);
}

static void rota_local_inexistente_retorna_false(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Fortaleza"};
    const char *validos[] = {"Olinda"};

    Rota rota = {0};
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 1, &rota));
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, "Fortaleza", validos, 1, &rota));

    grafo_liberar(&grafo);
}

static void rota_parametros_invalidos_retorna_false(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Olinda"};

    Rota rota = {0};
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 0, &rota));
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, "Recife", NULL, 1, &rota));
    VERIFICAR(!rota_vizinhoMaisProximo(NULL, "Recife", destinos, 1, &rota));
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, NULL, destinos, 1, &rota));
    VERIFICAR(!rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 1, NULL));

    grafo_liberar(&grafo);
}

static void rota_liberar_zera_e_aceita_null(void) {
    Grafo grafo = {0};
    montarMapa(&grafo);
    const char *destinos[] = {"Olinda", "Caruaru"};

    Rota rota = {0};
    rota_vizinhoMaisProximo(&grafo, "Recife", destinos, 2, &rota);

    rota_liberar(&rota);
    VERIFICAR(rota.ordem == NULL);
    VERIFICAR(rota.caminho == NULL);
    VERIFICAR(rota.quantidade == 0);
    VERIFICAR(rota.tamanhoCaminho == 0);
    rota_liberar(NULL);

    grafo_liberar(&grafo);
}

int main(void) {
    printf("== Roteirizacao (vizinho mais proximo) ==\n");
    EXECUTAR(rota_com_um_destino_e_o_caminho_minimo);
    EXECUTAR(rota_visita_sempre_o_mais_proximo);
    EXECUTAR(rota_concatena_os_trechos_sem_repetir_juncoes);
    EXECUTAR(rota_usa_distancia_do_grafo_e_nao_ordem_da_lista);
    EXECUTAR(rota_empate_escolhe_o_primeiro_da_lista);
    EXECUTAR(rota_destino_igual_a_origem);
    EXECUTAR(rota_destino_inalcancavel_retorna_false);
    EXECUTAR(rota_local_inexistente_retorna_false);
    EXECUTAR(rota_parametros_invalidos_retorna_false);
    EXECUTAR(rota_liberar_zera_e_aceita_null);
    return FINALIZAR();
}