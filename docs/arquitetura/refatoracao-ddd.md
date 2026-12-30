# Arquitetura do Rota Vital (U2, Parte 3: refatoração DDD)

Refatoração do backend para DDD, guiada por BDD e TDD, seguindo o planejamento da Parte 2 ([`docs/arquitetura/`](./README.md): mapa de contextos, ADRs e cenários). A API, o banco e as métricas não mudaram: o frontend e a stack de observabilidade continuam funcionando sem alteração.

- **Aplicação:** https://hemotrack-nrbm.onrender.com
- **API:** https://hemotrack-api-3ns9.onrender.com ([`/health`](https://hemotrack-api-3ns9.onrender.com/health) mostra a versão = commit em produção)

## Bounded contexts e camadas

Monólito modular (ADR [0003](./adr/0003-monolito-modular.md)): um pacote por contexto, cada um com as mesmas camadas.

```
backend/src/main/java/com/hemotrack/backend/
├── acesso/        cadastro, login (JWT), instituições e membros
├── estoque/       agregado Bolsa: cadastro, validade, reserva, lote
├── requisicao/    agregado Requisicao: pedido, aceite, recusa, alocação (HU06)
├── expedicao/     rota (Dijkstra), despacho, recebimento, monitoramento
├── indicadores/   painel da operação (só leitura)
├── compartilhado/ objetos de valor e exceções usados por mais de um contexto
├── config/        segurança, seeds, tratamento de erros, telemetria
└── relatorio/     benchmark de estruturas de dados (AED), fora do domínio

<contexto>/
├── apresentacao/        controllers e DTOs (HTTP)
├── negocio/aplicacao/   casos de uso e interface pública do contexto
├── negocio/dominio/     entidades, objetos de valor e regras (sem Spring Web)
└── dados/               repositórios e adaptadores (JPA, mapa, sensor)
```

**Fronteiras:** nenhum contexto acessa o repositório de outro. Cada um fala com os outros pela interface pública em `negocio/aplicacao`: `BolsasDoEstoque` (Estoque), `RequisicaoService` (Requisição) e `InstituicaoService.resumo` (Acesso). A regra é verificada a cada build por [`FronteirasEntreContextosTest`](../../backend/src/test/java/com/hemotrack/backend/arquitetura/FronteirasEntreContextosTest.java).

## Agregados e invariantes

- **`Requisicao`** (raiz): sem setters; muda de estado só por `aceitar`, `recusar`, `alterarPrioridade`, `alocar`, `despachar`, `confirmarRecebimento` e `cancelar`. Garante as invariantes I1 a I7: volume > 0, transições de status válidas, recusa com motivo, só ABERTA é alterada, alocação só quando ACEITA e com bolsas do hemocentro que aceitou, bolsa do tipo pedido, compatível em ABO/Rh e não vencida, e soma dos volumes cobrindo o pedido. A alocação é tudo ou nada.
- **`Bolsa`** (Estoque): a unidade física. `reservarPara`, `despachar`, `entregarEm`; "vencida" é calculada, nunca gravada (vence no próprio dia da validade).
- **Objetos de valor** (records imutáveis, validados no construtor): `Volume`, `TipoSanguineo`, `MotivoRecusa`, `PedidoDeHemocomponente`, `BolsaReservada` e `Validade` (compartilhado).
- Glossário: *Bolsa* é a unidade física; *Hemocomponente* é só o tipo (`TipoHemocomponente`).

## Diferenças em relação ao planejamento da Parte 2

| Planejado | Feito | Por quê |
| --- | --- | --- |
| VOs como `@Embedded` | VOs montados pela raiz sobre as mesmas colunas (`tipo`, `abo`, `rh`, `volume_ml`) | Produção usa `ddl-auto=update` no Neon: mudar colunas arriscava os dados |
| Alocação persistida dentro da Requisição | `alocar(bolsas, hoje)` valida I5 a I7; a reserva fica gravada no Estoque | Evita duplicar a mesma informação em dois agregados (como a saga da seção D.3) |
| Expedição e Indicadores com modelos próprios | Leem a `Requisicao` só pelo `RequisicaoService`, nunca pelo repositório | Mantém a fronteira sem copiar o modelo, enquanto é um monólito |
| Domínio sem framework | Entidades com anotações JPA; `Usuario` usa `@JsonIgnore` | Decisão registrada no ADR [0002](./adr/0002-jpa-no-dominio.md) |

## Testes (BDD e TDD na esteira)

```bash
cd backend && ./mvnw clean verify
```

Roda tudo de uma vez, também no CI (job `build-and-test`), e um teste vermelho barra o deploy:

- **Domínio, sem Spring:** `RequisicaoTest`, `BolsaTest` e um teste por objeto de valor.
- **Aplicação:** services com repositórios falsos (Mockito).
- **BDD:** [`alocar-bolsa.feature`](../../backend/src/test/resources/features/alocar-bolsa.feature) (HU06, 4 cenários em português, com Cucumber e HTTP real) a partir da spec em [`specs/`](../../specs/).
- **Aceitação e integração:** cenários Dado/Quando/Então por história e Spring + H2.
- **Arquitetura:** `FronteirasEntreContextosTest`.

Depois do deploy, o job `smoke` confere em produção que `/health` está UP com a versão do commit e que a API responde 401 sem token.

Evidências em [`evidencias/`](../entregas/infraestrutura-de-software/evidencias/): [TDD vermelho](../entregas/infraestrutura-de-software/evidencias/p3-c-tdd-vermelho.png), [TDD verde](../entregas/infraestrutura-de-software/evidencias/p3-c-tdd-verde.png), [Cucumber verde](../entregas/infraestrutura-de-software/evidencias/p3-c-cucumber-verde.png) e [teste de fumaça verde](../entregas/infraestrutura-de-software/evidencias/p3-d-fumaca-verde.png).

## Uso de IA

Usamos o Claude (Anthropic), declarado conforme a PO-CESAR-021. A IA ajudou a dividir a refatoração em passos pequenos, propor código e testes de cada passo e revisar os diffs. As decisões de projeto foram nossas (manter as colunas do banco, não persistir a alocação na Requisição, `cancelar()` só no domínio). Cada passo foi validado por nós antes do merge: leitura do diff, `./mvnw clean verify` local, CI verde, teste de fumaça depois do deploy e conferência manual das telas no frontend. Os commits e PRs são do grupo, que responde pelo código.
