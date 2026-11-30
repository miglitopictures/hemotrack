package com.hemotrack.backend.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.estoque.dados.BolsaRepository;
import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.E;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;

/**
 * Passos do cenario Gherkin da HU06 (alocar-bolsa.feature), escritos na linguagem ubiqua da Parte 2.
 * Ponta a ponta: chamadas HTTP reais na API (filtro JWT, controller, caso de uso, agregado Requisicao, banco).
 * So as bolsas entram direto pelo repositorio, porque a API (com razao) nao aceita cadastrar bolsa vencida.
 * O Cucumber cria uma instancia nova desta classe por cenario: os campos sao o estado do cenario.
 */
public class AlocacaoSteps {

    // CNPJ e e-mail unicos entre cenarios (o banco do contexto e compartilhado)
    private static final AtomicInteger SEQUENCIA = new AtomicInteger(1);

    @Value("${local.server.port}")
    private int porta;

    @Autowired
    private RelogioDeTeste relogio;

    @Autowired
    private BolsaRepository hemocomponentes;

    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<String, Long> bolsasPorCodigo = new HashMap<>();

    private String tokenHemocentro;
    private long hemocentroId;
    private long requisicaoId;
    private HttpResponse<String> respostaDaAlocacao;
    private HttpResponse<String> respostaDoAceite;


    // ---------- Contexto ----------

    @Dado("que hoje é {string}")
    public void queHojeE(String data) {
        relogio.definirHoje(LocalDate.parse(data));
    }


    @Dado("o hospital pediu {int} ml de {string} {string} {string}")
    public void oHospitalPediu(int volumeMl, String tipo, String abo, String rh) throws Exception {
        Instituicao hospital = instituicaoAprovada("HOSPITAL");
        Instituicao hemocentro = instituicaoAprovada("HEMOCENTRO");
        tokenHemocentro = hemocentro.token();
        hemocentroId = hemocentro.id();

        String corpo = """
            {"hospitalId":%d,"tipo":"%s","abo":"%s","rh":"%s","volumeMl":%d,"prioridade":"URGENCIA"}
            """.formatted(hospital.id(), tipo, abo, rh, volumeMl);
        HttpResponse<String> criada = post("/requisicoes", corpo, hospital.token());
        assertThat(criada.statusCode()).isEqualTo(200);
        requisicaoId = Long.parseLong(extrair(criada.body(), "id"));
    }

    // HU05 (#65): so aceita com estoque compativel; o estoque entra antes, nos passos "Dado"
    @Dado("o hemocentro aceitou a requisição")
    public void oHemocentroAceitouARequisicao() throws Exception {
        oHemocentroTentaAceitar();
        assertThat(respostaDoAceite.statusCode()).as(respostaDoAceite.body()).isEqualTo(200);
    }

    @Quando("o hemocentro tenta aceitar a requisição")
    public void oHemocentroTentaAceitar() throws Exception {
        respostaDoAceite = post("/requisicoes/" + requisicaoId + "/aceitar?hemocentroId=" + hemocentroId,
                                null, tokenHemocentro);
    }

    @Entao("o aceite é recusado por estoque insuficiente")
    public void oAceiteERecusadoPorEstoqueInsuficiente() {
        assertThat(respostaDoAceite.statusCode()).as(respostaDoAceite.body()).isEqualTo(422);
        assertThat(respostaDoAceite.body()).contains("estoque-insuficiente");
    }
    // ---------- Dado ----------

    @Dado("que o estoque tem a bolsa {string} de {string} {string} {string} com {int} ml e validade {string}")
    public void oEstoqueTemABolsa(String codigo, String tipo, String abo, String rh, int volumeMl, String validade) {
        LocalDate dataValidade = LocalDate.parse(validade);

        Bolsa bolsa = new Bolsa();
        bolsa.setCodigoBolsa(codigo);
        bolsa.setInstituicaoAtualId(hemocentroId);
        bolsa.setTipo(TipoHemocomponente.valueOf(tipo));
        bolsa.setAbo(TipoABO.valueOf(abo));
        bolsa.setRh(FatorRh.valueOf(rh));
        bolsa.setVolumeMl(volumeMl);
        bolsa.setDataColeta(dataValidade.minusDays(35));
        bolsa.setDataValidade(dataValidade);

        bolsasPorCodigo.put(codigo, hemocomponentes.save(bolsa).getId());
    }

    // ---------- Quando ----------

    @Quando("a técnica tenta alocar a bolsa {string} à requisição")
    public void aTecnicaTentaAlocarABolsa(String codigo) throws Exception {
        String corpo = "{\"hemocomponenteIds\":[" + bolsasPorCodigo.get(codigo) + "]}";
        respostaDaAlocacao = patch("/requisicoes/" + requisicaoId + "/alocar", corpo, tokenHemocentro);
    }

    // ---------- Entao ----------

    @Entao("a alocação é aceita")
    public void aAlocacaoEAceita() {
        assertThat(respostaDaAlocacao.statusCode()).as(respostaDaAlocacao.body()).isEqualTo(200);
    }

    // I5/I6: bolsa vencida ou incompativel -> 409
    @Entao("a alocação é recusada por conflito")
    public void aAlocacaoERecusadaPorConflito() {
        assertThat(respostaDaAlocacao.statusCode()).as(respostaDaAlocacao.body()).isEqualTo(409);
    }

    // I7: soma dos volumes menor que o pedido -> 400
    @Entao("a alocação é recusada por volume insuficiente")
    public void aAlocacaoERecusadaPorVolumeInsuficiente() {
        assertThat(respostaDaAlocacao.statusCode()).as(respostaDaAlocacao.body()).isEqualTo(400);
        assertThat(respostaDaAlocacao.body()).contains("volume-insuficiente");
    }

    @E("a requisição continua/fica com status {string}")
    public void aRequisicaoComStatus(String status) throws Exception {
        HttpResponse<String> consulta = get("/requisicoes/" + requisicaoId, tokenHemocentro);
        assertThat(consulta.statusCode()).isEqualTo(200);
        assertThat(consulta.body()).contains("\"status\":\"" + status + "\"");
    }

    // tudo ou nada: o status gravado da bolsa so muda se a alocacao foi aceita
    @E("a bolsa {string} continua/fica {string}")
    public void aBolsaComStatus(String codigo, String status) {
        Bolsa bolsa = hemocomponentes.findById(bolsasPorCodigo.get(codigo)).orElseThrow();
        assertThat(bolsa.getStatus().name()).isEqualTo(status);
    }

    // ---------- auxiliares (mesmo jeito do HistoriasAceitacaoTest) ----------

    private record Instituicao(long id, String token) { }

    // cadastra, aprova com o ADMIN_SISTEMA e faz login com o admin da instituicao
    private Instituicao instituicaoAprovada(String tipo) throws Exception {
        int n = SEQUENCIA.getAndIncrement();
        String email = "bdd-" + tipo.toLowerCase() + n + "@aprovada.test";
        String corpo = """
            {"instituicao":{"razaoSocial":"Instituicao BDD","cnpj":"%s","tipo":"%s",
             "endereco":"Rua Teste, 100","municipio":"Recife","telefone":null},
             "administrador":{"nome":"Admin BDD","email":"%s","senha":"senha123"}}
            """.formatted("%014d".formatted(30000000000000L + n), tipo, email);

        HttpResponse<String> cadastro = post("/instituicoes", corpo, null);
        assertThat(cadastro.statusCode()).as(cadastro.body()).isEqualTo(201);
        long id = Long.parseLong(extrair(cadastro.body(), "id"));

        String tokenAdmin = login("admin@hemotrack.test", "senha-admin-123");
        HttpResponse<String> aprovacao = patch("/instituicoes/" + id + "/aprovar", null, tokenAdmin);
        assertThat(aprovacao.statusCode()).isEqualTo(200);

        return new Instituicao(id, login(email, "senha123"));
    }

    private String login(String email, String senha) throws Exception {
        String corpo = "{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, senha);
        HttpResponse<String> resposta = post("/auth/login", corpo, null);
        assertThat(resposta.statusCode()).isEqualTo(200);
        return extrair(resposta.body(), "token");
    }

    // le o valor de um campo simples do JSON (o primeiro que aparecer)
    private String extrair(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\"\\s*:\\s*\"?([^\",}]+)").matcher(json);
        assertThat(m.find()).as("campo '%s' na resposta: %s", campo, json).isTrue();
        return m.group(1);
    }

    private HttpResponse<String> get(String caminho, String token) throws IOException, InterruptedException {
        return enviar(HttpRequest.newBuilder(uri(caminho)).GET(), token);
    }

    private HttpResponse<String> post(String caminho, String json, String token) throws IOException, InterruptedException {
        HttpRequest.BodyPublisher corpo;
        if (json == null) {
            corpo = HttpRequest.BodyPublishers.noBody();
        } else {
            corpo = HttpRequest.BodyPublishers.ofString(json);
        }
        return enviar(HttpRequest.newBuilder(uri(caminho)).header("Content-Type", "application/json").POST(corpo), token);
    }

    private HttpResponse<String> patch(String caminho, String json, String token) throws IOException, InterruptedException {
        HttpRequest.BodyPublisher corpo;
        if (json == null) {
            corpo = HttpRequest.BodyPublishers.noBody();
        } else {
            corpo = HttpRequest.BodyPublishers.ofString(json);
        }
        return enviar(HttpRequest.newBuilder(uri(caminho)).header("Content-Type", "application/json")
                          .method("PATCH", corpo), token);
    }

    private HttpResponse<String> enviar(HttpRequest.Builder requisicao, String token) throws IOException, InterruptedException {
        if (token != null) {
            requisicao.header("Authorization", "Bearer " + token);
        }
        return http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String caminho) {
        return URI.create("http://localhost:" + porta + caminho);
    }
}
