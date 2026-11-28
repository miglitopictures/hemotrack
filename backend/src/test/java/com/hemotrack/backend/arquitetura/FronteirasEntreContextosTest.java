package com.hemotrack.backend.arquitetura;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Fronteiras entre bounded contexts (U2 Parte 3, P8).
 *
 * Regra: um contexto nunca importa a camada de dados (repositorios) de outro.
 * Para ler ou mudar algo de outro contexto, usa a interface publica dele em negocio/aplicacao
 * (BolsasDoEstoque, RequisicaoService, InstituicaoService).
 *
 * config/ (seeds, seguranca) e relatorio/ ficam de fora: sao infraestrutura e trabalho de outras disciplinas.
 */
class FronteirasEntreContextosTest {

    private static final List<String> CONTEXTOS = List.of("acesso", "estoque", "requisicao", "expedicao", "indicadores");
    private static final Path RAIZ = Path.of("src/main/java/com/hemotrack/backend");

    @ParameterizedTest
    @ValueSource(strings = {"acesso", "estoque", "requisicao", "expedicao", "indicadores"})
    void contextoNaoImportaRepositorioDeOutroContexto(String contexto) throws IOException {
        List<String> violacoes = new ArrayList<>();

        try (Stream<Path> arquivos = Files.walk(RAIZ.resolve(contexto))) {
            for (Path arquivo : arquivos.filter(p -> p.toString().endsWith(".java")).toList()) {
                for (String linha : Files.readAllLines(arquivo)) {
                    for (String outro : CONTEXTOS) {
                        if (!outro.equals(contexto)
                                && linha.startsWith("import com.hemotrack.backend." + outro + ".dados.")) {
                            violacoes.add(RAIZ.relativize(arquivo) + ": " + linha);
                        }
                    }
                }
            }
        }

        assertTrue(violacoes.isEmpty(), "Imports que atravessam a fronteira:\n" + String.join("\n", violacoes));
    }
}
