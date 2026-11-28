package com.hemotrack.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// sobe o contexto inteiro com banco H2 em memoria, como os outros testes:
// nao depende do arquivo de desenvolvimento em backend/data (que pode estar corrompido ou em uso).
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:contexto;DB_CLOSE_DELAY=-1",
    "hemotrack.jwt.segredo=segredo-de-teste-com-pelo-menos-32-caracteres"
})
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}