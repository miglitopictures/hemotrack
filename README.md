# HemoTrack

![HemoTrack](./assets/Cover_Hemotrack.png)

Aplicação web para gestão e distribuição de hemocomponentes (bolsas de sangue) entre hemocentros e hospitais. O hospital faz o pedido; o hemocentro controla o estoque, reserva bolsas compatíveis, calcula a rota e despacha. Os dois acompanham o transporte, com alerta quando a temperatura sai da faixa da cadeia fria.

**[Aplicação](https://hemotrack-nrbm.onrender.com)** · **[API](https://hemotrack-api-3ns9.onrender.com/health)** · **[Vídeo do sistema](https://www.youtube.com/watch?v=TF_ChrQ34rE)** · **[Documentação](#documentação)**

> A API roda em plano gratuito e dorme sem uso: o primeiro acesso pode levar até 1 minuto. Todos os dados do projeto são sintéticos.

[![Tela inicial do HemoTrack](./assets/Image_Hemotrack.png)](https://hemotrack-nrbm.onrender.com)

## Funcionalidades

**Hospital**
- Cria requisições com componente, tipo sanguíneo, quantidade e prioridade (HU03)
- Acompanha o status de cada pedido e confirma o recebimento (HU04, HU08)

**Hemocentro**
- Cadastra bolsas e consulta o estoque por situação (HU02)
- Aceita ou recusa requisições, informando o motivo da recusa (HU05)
- Reserva bolsas compatíveis por ABO/Rh, com a validade mais próxima primeiro (HU06)
- Planeja a rota até o hospital e despacha o lote (HU07)
- Consulta os indicadores da operação (HU09)

**Os dois perfis**
- Cadastro da instituição, login e gestão de membros; a administração do HemoTrack aprova cada cadastro (HU01)
- Monitoramento do transporte, com localização e temperatura simuladas (HU08)

Regras e critérios de aceite em [`docs/historias.md`](./docs/historias.md).

### Ciclo de uma requisição

```mermaid
flowchart LR
  A[Pendente] --> B[Aceita]
  A --> C[Recusada]
  B --> D[Bolsas reservadas]
  D --> E[Em transporte]
  E --> F[Entregue]
```

## Tecnologias

| Camada | Stack |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Data JPA, Spring Security com JWT |
| Frontend | TypeScript, React 19, TanStack Router e Query, Vite, Tailwind CSS |
| Banco | PostgreSQL em produção e no Docker, H2 em desenvolvimento |
| Testes | JUnit 5, Mockito, Cucumber |
| Infraestrutura | Docker Compose, GitHub Actions, Render, Neon |
| Observabilidade | Prometheus, Grafana, Loki, Tempo |

## Como rodar

Com o [Docker](https://docs.docker.com/get-docker/) instalado:

```bash
git clone https://github.com/miglitopictures/hemotrack.git
cd hemotrack
cp .env.example .env
```

No `.env`, troque os valores de `POSTGRES_PASSWORD`, `JWT_SECRET` (mínimo de 32 caracteres), `ADMIN_SENHA` e `GRAFANA_ADMIN_PASSWORD`. Para começar com dados de demonstração, use também `HEMOTRACK_SEED_DADOS_SINTETICOS=true`. Depois:

```bash
docker compose up -d --build web   # só o sistema: banco, API e frontend
docker compose up -d --build       # o sistema e a stack de observabilidade
```

O sistema abre em `http://localhost:8081` e a API responde em `http://localhost:8080`. Com os dados de demonstração, entre com a senha `demo1234`:

| Perfil | Login |
|---|---|
| Hemocentro | `hemocentro@demo.hemotrack` |
| Hospital | `hospital@demo.hemotrack` |

Para desenvolver sem Docker, configurar o primeiro acesso, testar a API ou resolver problemas, siga o [guia de execução](./docs/como-rodar.md).

## Arquitetura

O backend é um monólito modular guiado por DDD, com um pacote por contexto:

| Contexto | Responsabilidade |
|---|---|
| `acesso` | cadastro, login, instituições e membros |
| `estoque` | bolsas, validade e reserva |
| `requisicao` | pedido, aceite, recusa e alocação |
| `expedicao` | rota, despacho, monitoramento e recebimento |
| `indicadores` | painel da operação |

Cada contexto se divide em `apresentacao`, `negocio` (`aplicacao` e `dominio`) e `dados`. Nenhum acessa o repositório de outro, e um [teste de arquitetura](./backend/src/test/java/com/hemotrack/backend/arquitetura/FronteirasEntreContextosTest.java) verifica essa regra a cada build.

Mais em [refatoração DDD](./docs/arquitetura/refatoracao-ddd.md) e nas [decisões de arquitetura](./docs/arquitetura/adr/).

## Testes e deploy

```bash
cd backend
./mvnw clean verify
```

O comando roda os testes de domínio, aplicação, integração, aceitação, BDD e arquitetura. O frontend ainda não tem testes automatizados.

No GitHub Actions, cada pull request passa pelos testes, pelo build do frontend e pelo build da imagem Docker. O merge na `main` publica no Render e termina com um teste de fumaça na API em produção. Detalhes em [`docs/deploy.md`](./docs/deploy.md).

## Observabilidade

O Compose completo reúne métricas, logs e traces do backend no Grafana, em `http://localhost:3000`, com dashboards da aplicação e da infraestrutura. Veja o [guia de observabilidade](./docs/observabilidade.md).

## Estrutura do repositório

| Pasta | Conteúdo |
|---|---|
| [`backend/`](./backend/) | API REST em Java e Spring Boot |
| [`frontend/`](./frontend/) | interface em React e TypeScript |
| [`docs/`](./docs/) | documentação, relatórios e evidências |
| [`specs/`](./specs/) | especificações que originam os cenários BDD |
| [`estruturas-dominio-c/`](./estruturas-dominio-c/) | estruturas de dados e algoritmos do domínio em C |
| [`estatistica/`](./estatistica/) | dados sintéticos e análise estatística |
| `grafana/`, `loki/`, `prometheus/`, `tempo/` | configuração da observabilidade |
| [`scripts/`](./scripts/) | carga sintética e verificação da observabilidade |

## Documentação

| Documento | Conteúdo |
|---|---|
| [Guia de execução](./docs/como-rodar.md) | instalação, primeiro acesso, testes e problemas comuns |
| [Histórias de usuário](./docs/historias.md) | regras e critérios de aceite, HU01 a HU09 |
| [Contrato da API](./docs/api/contrato-api.md) | rotas, formatos e erros |
| [Modelo de domínio](./docs/api/dominio.md) | entidades e enums |
| [Arquitetura](./docs/arquitetura/README.md) | mapa de contextos, ADRs, cenários e orçamento |
| [Deploy](./docs/deploy.md) | CI/CD, Render, Neon e variáveis de ambiente |
| [Observabilidade](./docs/observabilidade.md) | métricas, logs e traces |
| [Entregas acadêmicas](./docs/entregas/README.md) | vídeos, relatórios e evidências por disciplina |

## Equipe

| Nome | GitHub | Contribuições |
|---|---|---|
| Gabriel Cavalcante Barros de Oliveira | [@gabriel0livr](https://github.com/gabriel0livr) | Primeira versão da interface em React e integração com a API; stack de observabilidade |
| Lucas Bonfim Gomes | [@l-bonfim](https://github.com/l-bonfim) | Algoritmos do domínio em C e Java, com testes: estoque FEFO, índice hash, compatibilidade por matriz, rota pelo vizinho mais próximo, histórico e alocação integrada |
| Lucas Guilherme Pinheiro Valença Barbosa | [@LucasGuilhermeValenca](https://github.com/LucasGuilhermeValenca) | Processamento paralelo: cruzamento de requisições com estoque, benchmark e relatório |
| Lucas Moreira de Carvalho | [@J4keless](https://github.com/J4keless) | Estatística: dados sintéticos, medidas descritivas, painel de indicadores e relatório |
| Miguel Duarte de Barros | [@miglitopictures](https://github.com/miglitopictures) | Backend das histórias HU01 a HU09 e ligação das telas à API; contrato da API; testes; containers, pipeline e produção; arquitetura e refatoração DDD |
| Pablo Tamborini Nogueira | [@PTN81](https://github.com/PTN81) | Líder técnico; documentação das rotas de transportes e indicadores no contrato da API |
| Raysa Costa Queiroz | [@raysacq](https://github.com/raysacq) | Primeira versão das estruturas de dados: lista de estoque e fila de requisições em C e Java, grafo com Dijkstra em Java |
| Rodrigo Morais Silvestri de Castro Montenegro | [@rodrigomscmontenegro](https://github.com/rodrigomscmontenegro) | Primeiro deploy em produção, com Docker e Neon, deploy automático na esteira e sua documentação; cenários e orçamento da arquitetura |

Projeto Integrador do 3º período de Análise e Desenvolvimento de Sistemas, CESAR School, 2026.2.

## Uso de IA

Utilizamos a IA em nosso processo de trabalho, com incentivo da instituição e uso declarado conforme a PO-CESAR-021. Cada integrante escolheu suas ferramentas e respondeu pelo que entregou. Usamos Claude, Gemini, DeepSeek, Microsoft Copilot e NotebookLM, entre outras, em pesquisa, planejamento, código, testes e documentação.

Parte do código foi escrita à mão, parte foi gerada, e as decisões de projeto foram do grupo. As mudanças passaram por revisão de código e, no backend, por testes automatizados, com TDD em várias das regras de negócio.

Duas entregas detalham como a IA foi usada: [container, TDD e deploy](./docs/entregas/infraestrutura-de-software/container-tdd-deploy.md#uso-de-ia) e [refatoração DDD](./docs/arquitetura/refatoracao-ddd.md#uso-de-ia).
