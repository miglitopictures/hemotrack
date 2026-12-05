package com.hemotrack.backend.requisicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.estoque.negocio.aplicacao.EstoqueIndexado;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes.Operacao;
import com.hemotrack.backend.estoque.negocio.aplicacao.HistoricoOperacoes.TipoOperacao;
import com.hemotrack.backend.expedicao.negocio.dominio.GrafoTransporte;
import com.hemotrack.backend.requisicao.negocio.aplicacao.AlocadorRequisicoes.Resultado;
import com.hemotrack.backend.requisicao.negocio.aplicacao.AlocadorRequisicoes.Status;
import com.hemotrack.backend.requisicao.negocio.dominio.Compatibilidade;

class AlocadorRequisicoesTest {

    record BolsaTeste(long id, int validadeDias, TipoABO abo, FatorRh rh, TipoHemocomponente componente,
                      long instituicaoId, boolean emTransito) {
    }

    record RequisicaoTeste(long id, long hospitalId, TipoABO abo, FatorRh rh, TipoHemocomponente componente) {
    }

    private static final long HEMOCENTRO_RECIFE = 1;
    private static final long HEMOCENTRO_ISOLADO = 2;
    private static final long HOSPITAL_CARUARU = 20;
    private static final long HOSPITAL_OLINDA = 30;
    private static final long HOSPITAL_FORA_DO_MAPA = 40;

    private static final Map<Long, String> MUNICIPIOS = Map.of(
            HEMOCENTRO_RECIFE, "Recife",
            HEMOCENTRO_ISOLADO, "Fernando de Noronha",
            HOSPITAL_CARUARU, "Caruaru",
            HOSPITAL_OLINDA, "Olinda",
            HOSPITAL_FORA_DO_MAPA, "Fortaleza");

    private static final AlocadorRequisicoes.RegrasAlocacao<BolsaTeste, RequisicaoTeste> REGRAS =
            new AlocadorRequisicoes.RegrasAlocacao<>() {

                @Override
                public long idBolsa(BolsaTeste bolsa) {
                    return bolsa.id();
                }

                @Override
                public long idRequisicao(RequisicaoTeste requisicao) {
                    return requisicao.id();
                }

                @Override
                public boolean podeAtender(BolsaTeste bolsa, RequisicaoTeste requisicao) {
                    return !bolsa.emTransito()
                            && bolsa.componente() == requisicao.componente()
                            && Compatibilidade.podeReceber(bolsa.componente(), bolsa.abo(), bolsa.rh(),
                                    requisicao.abo(), requisicao.rh());
                }

                @Override
                public String municipioDaBolsa(BolsaTeste bolsa) {
                    return MUNICIPIOS.get(bolsa.instituicaoId());
                }

                @Override
                public String municipioDoHospital(RequisicaoTeste requisicao) {
                    return MUNICIPIOS.get(requisicao.hospitalId());
                }
            };

    private FilaRequisicoes<RequisicaoTeste> fila;
    private EstoqueIndexado<BolsaTeste> estoque;
    private HistoricoOperacoes<BolsaTeste> historico;
    private GrafoTransporte grafo;
    private AlocadorRequisicoes<BolsaTeste, RequisicaoTeste> alocador;

    @BeforeEach
    void setUp() {
        fila = new FilaRequisicoes<>();
        estoque = new EstoqueIndexado<>(8, BolsaTeste::id, Comparator.comparingInt(BolsaTeste::validadeDias));
        historico = new HistoricoOperacoes<>(BolsaTeste::id);

        grafo = new GrafoTransporte();
        grafo.adicionarConexaoBidirecional("Recife", "Olinda", 7);
        grafo.adicionarConexaoBidirecional("Recife", "Jaboatão dos Guararapes", 18);
        grafo.adicionarConexaoBidirecional("Jaboatão dos Guararapes", "Vitória de Santo Antão", 40);
        grafo.adicionarConexaoBidirecional("Vitória de Santo Antão", "Gravatá", 35);
        grafo.adicionarConexaoBidirecional("Gravatá", "Caruaru", 50);
        grafo.adicionarLocal("Fernando de Noronha");

        alocador = new AlocadorRequisicoes<>(grafo, REGRAS);
    }

    private void adicionarBolsa(long id, int validade, TipoABO abo, FatorRh rh, TipoHemocomponente componente) {
        estoque.inserir(new BolsaTeste(id, validade, abo, rh, componente, HEMOCENTRO_RECIFE, false));
    }

    private void adicionarBolsaONegativo(long id, int validade) {
        adicionarBolsa(id, validade, TipoABO.O, FatorRh.NEGATIVO, TipoHemocomponente.HEMACIAS);
    }

    private void adicionarPedido(long id, long hospital, TipoABO abo, FatorRh rh) {
        fila.enfileirar(new RequisicaoTeste(id, hospital, abo, rh, TipoHemocomponente.HEMACIAS));
    }

    private Resultado<BolsaTeste, RequisicaoTeste> alocar() {
        return alocador.alocarProxima(fila, estoque, historico);
    }

    private static List<Long> ids(List<BolsaTeste> bolsas) {
        return bolsas.stream().map(BolsaTeste::id).toList();
    }

    private void verificarQueNadaMudou(int bolsasNoEstoque) {
        assertEquals(1, fila.tamanho());
        assertEquals(bolsasNoEstoque, estoque.tamanho());
        assertTrue(historico.estaVazio());
    }

    @Nested
    @DisplayName("escolha da bolsa")
    class EscolhaDaBolsa {

        @Test
        void alocaACompativelDeMenorValidade() {
            adicionarBolsa(1, 20, TipoABO.A, FatorRh.POSITIVO, TipoHemocomponente.HEMACIAS);
            adicionarBolsa(2, 5, TipoABO.O, FatorRh.NEGATIVO, TipoHemocomponente.HEMACIAS);
            adicionarBolsa(3, 10, TipoABO.A, FatorRh.POSITIVO, TipoHemocomponente.HEMACIAS);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.A, FatorRh.POSITIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.OK, resultado.status());
            assertTrue(resultado.alocou());
            assertEquals(2L, resultado.bolsa().id());
            assertEquals(5001L, resultado.requisicao().id());
        }

        @Test
        void nuncaAlocaIncompativelMesmoVencendoAntes() {
            adicionarBolsa(1, 3, TipoABO.B, FatorRh.POSITIVO, TipoHemocomponente.HEMACIAS);
            adicionarBolsa(2, 4, TipoABO.A, FatorRh.POSITIVO, TipoHemocomponente.HEMACIAS);
            adicionarBolsa(3, 10, TipoABO.A, FatorRh.NEGATIVO, TipoHemocomponente.HEMACIAS);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.A, FatorRh.NEGATIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.OK, resultado.status());
            assertEquals(3L, resultado.bolsa().id());
        }

        @Test
        void respeitaOComponentePedido() {
            adicionarBolsa(1, 2, TipoABO.A, FatorRh.POSITIVO, TipoHemocomponente.PLASMA);
            adicionarBolsa(2, 9, TipoABO.A, FatorRh.POSITIVO, TipoHemocomponente.HEMACIAS);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.A, FatorRh.POSITIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.OK, resultado.status());
            assertEquals(2L, resultado.bolsa().id());
        }

        @Test
        void ignoraBolsaEmTransito() {
            estoque.inserir(new BolsaTeste(1, 2, TipoABO.O, FatorRh.NEGATIVO, TipoHemocomponente.HEMACIAS,
                    HEMOCENTRO_RECIFE, true));
            adicionarBolsaONegativo(2, 9);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.OK, resultado.status());
            assertEquals(2L, resultado.bolsa().id());
        }

        @Test
        void pulaCompativelSemRotaEUsaAProxima() {
            estoque.inserir(new BolsaTeste(1, 2, TipoABO.O, FatorRh.NEGATIVO, TipoHemocomponente.HEMACIAS,
                    HEMOCENTRO_ISOLADO, false));
            adicionarBolsaONegativo(2, 9);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.OK, resultado.status());
            assertEquals(2L, resultado.bolsa().id());
            assertEquals(List.of(1L), ids(estoque.listar()));
        }
    }

    @Nested
    @DisplayName("efeitos da alocação")
    class Efeitos {

        @Test
        void bolsaAlocadaSaiDoEstoque() {
            adicionarBolsaONegativo(1, 5);
            adicionarBolsaONegativo(2, 9);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.OK, alocar().status());

            assertEquals(List.of(2L), ids(estoque.listar()));
            assertTrue(estoque.buscarPorId(1).isEmpty());
        }

        @Test
        void registraAAlocacaoNoHistorico() {
            adicionarBolsaONegativo(1, 5);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.OK, alocar().status());

            Operacao<BolsaTeste> operacao = historico.topo().orElseThrow();
            assertEquals(TipoOperacao.ALOCACAO, operacao.tipo());
            assertEquals(1L, operacao.elemento().id());
            Long requisicaoEsperada = 5001L;
            assertEquals(requisicaoEsperada, operacao.requisicaoId());
            assertEquals(1, historico.tamanho());
        }

        @Test
        void requisicaoAtendidaSaiDaFila() {
            adicionarBolsaONegativo(1, 5);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);
            adicionarPedido(5002, HOSPITAL_OLINDA, TipoABO.A, FatorRh.POSITIVO);

            assertEquals(Status.OK, alocar().status());

            assertEquals(1, fila.tamanho());
            assertEquals(5002L, fila.frente().orElseThrow().id());
        }

        @Test
        void calculaOCaminhoAteOHospital() {
            adicionarBolsaONegativo(1, 5);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.OK, resultado.status());
            assertEquals(143.0, resultado.rota().pesoTotal(), 1e-9);
            assertEquals(List.of("Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão", "Gravatá", "Caruaru"),
                    resultado.rota().locais());
        }

        @Test
        void atendeOsPedidosNaOrdemDaFila() {
            adicionarBolsaONegativo(1, 5);
            adicionarBolsaONegativo(2, 9);
            adicionarPedido(5001, HOSPITAL_OLINDA, TipoABO.O, FatorRh.NEGATIVO);
            adicionarPedido(5002, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            Resultado<BolsaTeste, RequisicaoTeste> primeiro = alocar();
            assertEquals(Status.OK, primeiro.status());
            assertEquals(5001L, primeiro.requisicao().id());
            assertEquals(1L, primeiro.bolsa().id());
            assertEquals(7.0, primeiro.rota().pesoTotal(), 1e-9);

            Resultado<BolsaTeste, RequisicaoTeste> segundo = alocar();
            assertEquals(Status.OK, segundo.status());
            assertEquals(5002L, segundo.requisicao().id());
            assertEquals(2L, segundo.bolsa().id());

            assertEquals(2, historico.tamanho());
            assertTrue(fila.estaVazia());
            assertTrue(estoque.estaVazio());
        }

        @Test
        void desfazerAlocacaoDevolveABolsa() {
            adicionarBolsaONegativo(1, 5);
            adicionarBolsaONegativo(2, 9);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.OK, alocar().status());
            assertTrue(historico.desfazer(estoque));

            assertEquals(List.of(1L, 2L), ids(estoque.listar()));
            assertTrue(estoque.buscarPorId(1).isPresent());
            assertTrue(historico.estaVazio());
        }
    }

    @Nested
    @DisplayName("quando não aloca")
    class SemAlocacao {

        @Test
        void semBolsaCompativelNaoAlteraNada() {
            adicionarBolsa(1, 5, TipoABO.A, FatorRh.POSITIVO, TipoHemocomponente.HEMACIAS);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.SEM_COMPATIVEL, resultado.status());
            assertFalse(resultado.alocou());
            assertNull(resultado.bolsa());
            assertNull(resultado.rota());
            verificarQueNadaMudou(1);
            assertEquals(5001L, fila.frente().orElseThrow().id());
        }

        @Test
        void estoqueVazioRetornaSemCompativel() {
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.SEM_COMPATIVEL, alocar().status());
            verificarQueNadaMudou(0);
        }

        @Test
        void filaVaziaRetornaStatusProprio() {
            adicionarBolsaONegativo(1, 5);

            Resultado<BolsaTeste, RequisicaoTeste> resultado = alocar();

            assertEquals(Status.FILA_VAZIA, resultado.status());
            assertNull(resultado.requisicao());
            assertEquals(1, estoque.tamanho());
            assertTrue(historico.estaVazio());
        }

        @Test
        void hospitalForaDoMapaNaoAlteraNada() {
            adicionarBolsaONegativo(1, 5);
            adicionarPedido(5001, HOSPITAL_FORA_DO_MAPA, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.SEM_ROTA, alocar().status());
            verificarQueNadaMudou(1);
        }

        @Test
        void hospitalSemCadastroNaoAlteraNada() {
            adicionarBolsaONegativo(1, 5);
            adicionarPedido(5001, 999, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.SEM_ROTA, alocar().status());
            verificarQueNadaMudou(1);
        }

        @Test
        void hemocentroSemLigacaoComOHospitalNaoAlteraNada() {
            estoque.inserir(new BolsaTeste(1, 5, TipoABO.O, FatorRh.NEGATIVO, TipoHemocomponente.HEMACIAS,
                    HEMOCENTRO_ISOLADO, false));
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            assertEquals(Status.SEM_ROTA, alocar().status());
            verificarQueNadaMudou(1);
        }

        @Test
        void parametrosNulosLancamExcecao() {
            adicionarBolsaONegativo(1, 5);
            adicionarPedido(5001, HOSPITAL_CARUARU, TipoABO.O, FatorRh.NEGATIVO);

            assertThrows(NullPointerException.class, () -> new AlocadorRequisicoes<>(null, REGRAS));
            assertThrows(NullPointerException.class,
                    () -> new AlocadorRequisicoes<BolsaTeste, RequisicaoTeste>(grafo, null));
            assertThrows(NullPointerException.class, () -> alocador.alocarProxima(null, estoque, historico));
            assertThrows(NullPointerException.class, () -> alocador.alocarProxima(fila, null, historico));
            assertThrows(NullPointerException.class, () -> alocador.alocarProxima(fila, estoque, null));
            verificarQueNadaMudou(1);
        }
    }
}