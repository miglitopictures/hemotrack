# HemoTrack - Plataforma de Distribuição de Hemocomponentes

> Projeto Integrador de Programação Orientada a Objetos (POO)  
> CESAR School · 3º Semestre · 2026.2

![Logo Hemotrack](./assets/Cover_Hemotrack.png)

## O que é o HemoTrack?

Uma aplicação web que gerencia e distribui hemocomponentes (bolsas de sangue) entre hemocentros e hospitais. O sistema controla estoque, recebe requisições de hospitais, seleciona bolsas compatíveis (por tipo sanguíneo e validade), calcula rotas de entrega respeitando a cadeia fria, e monitora a temperatura durante o transporte.

## Tecnologias

| Camada | Stack |
|--------|-------|
| **Backend (API)** | Java 21, Spring Boot 4, Spring Security + JWT, H2 (dev) / Postgres (prod), OpenTelemetry (OTLP), Grafana Cloud |
| **Frontend (Interface)** | TypeScript, React 19, TanStack Router + TanStack Query, Vite, Tailwind CSS |
| **CI/CD** | GitHub Actions (build, testes e imagem Docker) + Render (deploy automático) |
| **Containers** | Docker (multi-stage) + Docker Compose (Postgres + API + frontend com nginx) |
| **Versionamento** | Git/GitHub |
| **Docs** | Markdown |

---

## Entrega final: observabilidade

A stack local agora inclui Prometheus, Grafana, Node Exporter, cAdvisor, Loki,
Tempo, Alloy e carga sintetica, alem de banco, API e frontend.
Veja [como executar e validar](docs/observabilidade/README.md) e o
[guia de apresentacao para o grupo](docs/observabilidade/APRESENTACAO.md).
Configure tambem `GRAFANA_ADMIN_PASSWORD`, `ADMIN_EMAIL` e `ADMIN_SENHA` no `.env`.
O Actuator usa a porta interna 8082; `/actuator/**` nao e servido pela porta publica.

## Arquitetura (U2, Parte 3: refatoração DDD)

Backend refatorado para DDD com BDD e TDD. A API, o banco e as métricas não mudaram.

- **Contextos:** um pacote por bounded context em `backend/src/main/java/com/hemotrack/backend/`: `acesso`, `estoque`, `requisicao`, `expedicao` e `indicadores` (mais `compartilhado` e `config`).
- **Camadas:** dentro de cada contexto, `apresentacao/` (controllers e DTOs), `negocio/aplicacao/` (casos de uso e interface pública), `negocio/dominio/` (entidades, objetos de valor e regras) e `dados/` (repositórios). Nenhum contexto acessa o repositório de outro.
- **Agregados:**
  - `Requisicao` em [`requisicao/negocio/dominio/`](./backend/src/main/java/com/hemotrack/backend/requisicao/negocio/dominio/Requisicao.java): raiz com as invariantes I1 a I7.
  - `Bolsa` em [`estoque/negocio/dominio/`](./backend/src/main/java/com/hemotrack/backend/estoque/negocio/dominio/Bolsa.java): reservar, despachar e entregar.
- **Como rodar os testes:** `cd backend && ./mvnw clean verify` roda os unitários, o cenário Cucumber ([`alocar-bolsa.feature`](./backend/src/test/resources/features/alocar-bolsa.feature)) e o teste de arquitetura. O relatório do Cucumber fica em `backend/target/cucumber-report.html`.
- **Spec (SDD):** [`specs/requisicao/alocar-bolsa-compativel/spec.md`](./specs/requisicao/alocar-bolsa-compativel/spec.md).
- **Detalhes e diferenças em relação à Parte 2:** [`docs/arquitetura/refatoracao-ddd.md`](./docs/arquitetura/refatoracao-ddd.md). Planejamento da Parte 2: [`docs/arquitetura/`](./docs/arquitetura/).
- **Aplicação:** https://hemotrack-nrbm.onrender.com
- **API:** https://hemotrack-api-3ns9.onrender.com ([`/health`](https://hemotrack-api-3ns9.onrender.com/health) mostra a versão em produção)

## Uso de IA (U2, Parte 3)

Declarado conforme a PO-CESAR-021 (categoria Condicionado).

- **Ferramenta:** Claude (Anthropic).
- **Finalidade:** dividir a refatoração em passos pequenos, rascunhar código e testes de cada passo e revisar os diffs. As decisões de projeto foram do grupo.
- **Como foi validado:** cada passo passou por leitura do diff, `./mvnw clean verify` local, CI verde no PR, teste de fumaça depois do deploy e conferência manual das telas no frontend.

Mais detalhes em [Uso de IA](./docs/arquitetura/refatoracao-ddd.md#uso-de-ia).

---

## Entregas

### Entrega 01 — 31/08

Histórias de usuário definidas, protótipo Lo-Fi no Figma e screencast publicados. **Concluída.**
- [Protótipo Lo-Fi no Figma](https://www.figma.com/proto/o33X78ZoRifSqpQZyOuI2U/Hemotrack---Prototipo-LOFI?node-id=21-9&p=f&t=jxS6u0a4MgkJWZHt-1&scaling=min-zoom&content-scaling=fixed&page-id=0%3A1&starting-point-node-id=21%3A9)

- [Screencast navegando o protótipo (YouTube)](https://www.youtube.com/watch?v=_Mo2xrN9wh8)

### Entrega 02 — 21/09

Nesta entrega foram desenvolvidas as funcionalidades e os screencasts de criação de requisições e acompanhamento de status pelo hospital, no projeto HemoTrack, incluindo:

#### [Screencast atualizado do sistema (YouTube)](https://www.youtube.com/watch?v=YCow7kq3mf8)
[![Print Hemotrack](./assets/Image_Hemotrack.png)](https://www.youtube.com/watch?v=YCow7kq3mf8)

* HU03 — Criar requisição de hemocomponentes: o hospital informa componente, tipo sanguíneo, quantidade e prioridade, e o sistema registra a solicitação como "Pendente"
* HU04 — Visualizar e acompanhar requisições: o hospital vê a lista de suas próprias requisições, os detalhes de cada uma, e acompanha a mudança de status (por exemplo, de "Pendente" para "Aceita" quando o hemocentro aprova)

- 📄 [Documento com as histórias](https://github.com/miglitopictures/hemotrack/blob/main/docs/historias.md)



- Issue / Bug tracker:
  <img width="1212" height="401" alt="Captura de Tela 2026-09-21 às 11 51 16" src="https://github.com/user-attachments/assets/fec3d16d-8371-4d1d-8af8-9e89f02d6f46" />


### Entrega 03 — 19/10

Nesta entrega foram implementadas as funcionalidades de cadastro e acesso à plataforma e de análise de requisições pelo hemocentro, incluindo:

#### [Screencast da Entrega 03 (YouTube)](https://www.youtube.com/watch?v=iB-88JZbX7M)
[![Alt](./assets/cadastro_e3-poo-imagem.png)](https://www.youtube.com/watch?v=iB-88JZbX7M)

* HU01 — Cadastro e acesso à plataforma: o hospital ou hemocentro cadastra a instituição e o administrador, o administrador do HemoTrack aprova o cadastro e, no login, cada perfil é direcionado ao seu ambiente (hospital, hemocentro ou administração). O CNPJ é único: o cenário de CNPJ duplicado não aparece no vídeo, mas está implementado e coberto pelos testes automatizados (`CadastroServiceTest`).
* HU05 — Analisar e aceitar ou recusar requisições: o hemocentro vê as requisições recebidas, aceita as que consegue atender ou recusa informando o motivo. O hospital acompanha a decisão: o status muda para "Aceita" (com o hemocentro responsável) ou "Recusada" (com o motivo registrado).

Histórias completas: [docs/historias.md](https://github.com/miglitopictures/hemotrack/blob/main/docs/historias.md)

### Entrega 04 — 09/11

Nesta entrega foram implementadas as histórias restantes, que completam o ciclo da bolsa de sangue: do estoque do hemocentro até a entrega no hospital, com indicadores da operação, incluindo:

#### [Screencast do sistema da Entrega 04 (YouTube)](https://www.youtube.com/watch?v=TF_ChrQ34rE)
[![Screencast do sistema da Entrega 04](https://img.youtube.com/vi/TF_ChrQ34rE/maxresdefault.jpg)](https://www.youtube.com/watch?v=TF_ChrQ34rE)

#### [Screencast da explicação do código (YouTube)](https://www.youtube.com/watch?v=ZjZrRQ9FFD0)
[![Explicação do código da Entrega 04](https://img.youtube.com/vi/ZjZrRQ9FFD0/maxresdefault.jpg)](https://www.youtube.com/watch?v=ZjZrRQ9FFD0)

#### Histórias implementadas

* HU02 — Gerenciamento do estoque de hemocomponentes: o hemocentro cadastra bolsas (identificação, hemocomponente, tipo sanguíneo, datas de coleta e validade) e visualiza o estoque com o status de cada uma (Disponível, Reservada, Utilizada, Vencida). Bolsas vencidas ou reservadas não ficam disponíveis para novas requisições.
* HU06 — Selecionar hemocomponentes compatíveis: para uma requisição aceita, o hemocentro vê só as bolsas compatíveis e disponíveis (regras ABO/Rh por hemocomponente, em `Compatibilidade.java`), ordenadas pela validade mais próxima (FEFO), e reserva a quantidade solicitada.
* HU07 — Planejar a distribuição: com as bolsas selecionadas, o sistema apresenta a origem (hemocentro), o destino (hospital da requisição) e uma rota calculada sobre um grafo simplificado. Requisição não aceita não pode ser distribuída.
* HU08 — Monitorar o transporte: hospital e hemocentro acompanham o status, a localização (GPS simulado) e a temperatura simulada do transporte, com alerta quando a temperatura sai do intervalo da cadeia fria. Ao registrar a entrega, o transporte é finalizado e a requisição passa para "Entregue".
* HU09 — Visualizar indicadores da operação: painel com bolsas disponíveis, bolsas próximas do vencimento, requisições pendentes, em transporte e entregues, componentes mais solicitados e estoque por tipo sanguíneo.

Histórias completas: [docs/historias.md](https://github.com/miglitopictures/hemotrack/blob/main/docs/historias.md)

- Issue / Bug tracker:

  ![Issue tracker da Entrega 04](./assets/print-issues-entrega-4-poo.png)


## Como rodar na sua máquina

### Jeito rápido: Docker Compose

Com o [Docker](https://docs.docker.com/get-docker/) instalado, o banco (Postgres), a API e o frontend sobem com um comando, sem instalar Java nem Node:

```bash
git clone https://github.com/miglitopictures/hemotrack.git
cd hemotrack
cp .env.example .env      # preencha POSTGRES_PASSWORD, JWT_SECRET e ADMIN_SENHA
docker compose up -d --build
```

- O build da imagem **roda todos os testes**: se algum falhar, a imagem não é gerada.
- A API só sobe depois que o banco passa no healthcheck.
- Conferir: `docker compose ps` (os três serviços `healthy`), a API `healthy` pelo healthcheck interno em 8082 e o sistema em `http://localhost:8081`.
- Parar: `docker compose down` (os dados ficam no volume `dados-postgres`; `down -v` apaga).

Para desenvolver (com recarregamento automático do código), siga o passo a passo completo a seguir.

### Pré-requisitos (instale antes de começar)

#### 1. Git
Pra clonar o repositório.

| SO | Como instalar |
|---|---|
| **Linux (Debian/Ubuntu)** | `sudo apt install git` |
| **Linux (Fedora)** | `sudo dnf install git` |
| **macOS** | `xcode-select --install` ou `brew install git` |
| **Windows** | `winget install Git.Git` ou [git-scm.com](https://git-scm.com) |

Confirme com: `git --version`

#### 2. JDK 21 ou superior
Pra rodar o backend Java.

| SO | Como instalar |
|---|---|
| **Linux (Debian/Ubuntu)** | `sudo apt install openjdk-21-jdk` |
| **Linux (Fedora)** | `sudo dnf install java-21-openjdk-devel` |
| **macOS** | `brew install openjdk@21` (depois `export PATH="/opt/homebrew/opt/openjdk@21/bin:$PATH"` no `~/.zshrc` ou `~/.bash_profile`) |
| **Windows** | `winget install EclipseAdoptium.Temurin.21.JDK` ou [adoptium.net](https://adoptium.net) |

Confirme com: `java -version` (deve aparecer 21 ou maior)

#### 3. Node.js 20.19+ e npm
Pra rodar o frontend React (o Vite 8 não roda em versões anteriores).

| SO | Como instalar |
|---|---|
| **Linux/macOS** | [nvm](https://github.com/nvm-sh/nvm): `nvm install --lts`, ou `brew install node` |
| **Windows** | `winget install OpenJS.NodeJS.LTS` ou [nodejs.org](https://nodejs.org) |

Confirme com: `node --version` e `npm --version`

---

### 1. Clone o repositório

```bash
git clone https://github.com/miglitopictures/hemotrack.git
cd hemotrack
```

### 2. Configure o `.env` do backend (obrigatório)

A aplicação **não sobe** sem um segredo para assinar os tokens de login.

```bash
cp backend/.env.example backend/.env
openssl rand -base64 48    # cole o resultado em JWT_SECRET
```

No mesmo arquivo, preencha também `ADMIN_EMAIL` e `ADMIN_SENHA`. São opcionais,
mas é esse usuário que aprova os cadastros — sem ele, nenhuma instituição
consegue operar.

O `.env` está no `.gitignore`: cada pessoa gera o seu.

### 3. Levante o Backend (terminal 1)

```bash
cd backend
./mvnw spring-boot:run    # macOS/Linux
mvnw.cmd spring-boot:run  # Windows
```

**Esperado:** `Started BackendApplication in X seconds`, e o backend em
`http://localhost:8080`. Deixe o terminal aberto.

### 4. Levante o Frontend (terminal 2)

```bash
cd frontend
npm install  # primeira vez só
npm run dev
```

**Esperado:** `Local: http://localhost:8081/`. Deixe o terminal aberto.

### 5. Crie uma conta e aprove

O sistema exige login, e toda instituição nova nasce pendente de aprovação.

1. Em `http://localhost:8081/cadastro`, cadastre um hospital ou hemocentro.
   Você entra automaticamente e cai na tela **Cadastro em análise**.
2. Numa janela anônima, entre em `/login` com o `ADMIN_EMAIL` e `ADMIN_SENHA`
   do seu `.env`. Você cai em **/admin** — clique em **Aprovar**.
3. Volte à primeira janela e clique em **Verificar novamente**. O painel abre.

Cadastre **um hospital e um hemocentro** para ver os dois lados do sistema.

### Dados de demonstração (opcional)

Para não começar com o sistema vazio (indicadores, transportes, requisições em todas as etapas), suba o backend com o seed de dados sintéticos:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.arguments=--hemotrack.seed.dados-sinteticos=true
```

Cria 5 instituições já aprovadas, 80 bolsas e 20 requisições (abertas, aceitas, alocadas, 2 em transporte saindo de Recife, entregues e recusadas). Rodar de novo não duplica nada. Logins, todos com a senha `demo1234`:

| Login | Instituição |
|---|---|
| `hemocentro@demo.hemotrack` | Hemocentro Capibaribe (Recife) |
| `hemocentro.agreste@demo.hemotrack` | Hemocentro do Agreste (Caruaru) |
| `hospital@demo.hemotrack` | Hospital Mar Azul (Olinda) |
| `hospital.garanhuns@demo.hemotrack` | Hospital Regional Serra Verde (Garanhuns) |
| `hospital.petrolina@demo.hemotrack` | Hospital do Sertao (Petrolina) |

Desligado por padrão e nunca ligado no Render. Com Docker Compose, coloque `HEMOTRACK_SEED_DADOS_SINTETICOS=true` no `.env` da raiz antes do `docker compose up`.

### 6. Parar a aplicação

`Ctrl+C` em cada terminal.

> Guia detalhado, roteiro de testes da API e banco H2 em
> [`docs/como-rodar.md`](./docs/como-rodar.md).

---

## Estrutura do projeto

```
hemotrack/
├── .github/workflows/ci.yml   ← esteira: testes, build, imagem e deploy
├── backend/                    ← API REST em Java/Spring Boot
│   ├── src/main/java/         ← código-fonte, um pacote por bounded context (ver Arquitetura)
│   ├── src/test/java/         ← testes (domínio, aplicação, BDD, aceitação, arquitetura)
│   ├── src/test/resources/features/ ← cenários Gherkin (Cucumber)
│   ├── Dockerfile             ← imagem da API (multi-stage, roda os testes no build)
│   ├── pom.xml                ← dependências Maven
│   └── mvnw / mvnw.cmd        ← Maven (não instale, usa esse)
├── frontend/                   ← Interface em React/TypeScript/Vite (SPA)
│   ├── src/
│   ├── Dockerfile, nginx.conf ← imagem do frontend (build do Vite servido pelo nginx)
│   ├── package.json           ← dependências npm
│   └── vite.config.ts         ← configuração do Vite
├── specs/                      ← specs (SDD) que originam os cenários BDD
├── docs/                       ← Documentação
│   ├── arquitetura/           ← planejamento DDD da U2 (mapa de contextos, ADRs, cenários)
│   ├── como-rodar.md          ← guia completo de execução e testes
│   ├── historias.md           ← histórias de usuário (HU01-HU09)
│   ├── api/                   ← contrato da API e modelo de domínio
│   ├── deploy.md              ← CI/CD, Render e variáveis de ambiente
│   ├── desafio-pi.md          ← entrega do Desafio do PI (testes, pipeline, decisões)
│   ├── evidencias/            ← prints das entregas (E1 a E3 e U2 Parte 3)
│   ├── telemetria.md          ← métricas via OpenTelemetry + Grafana Cloud
│   └── notas/                 ← notas de design
├── compose.yaml                ← Postgres + API + frontend com um comando
├── .env.example                ← modelo das variáveis do Compose
└── README.md                   ← você está aqui
```

---

## Histórias de Usuário (Funcionalidades)

| # | Descrição | Status |
|---|-----------|--------|
| HU01 | Cadastro e login de instituição | Pronto |
| HU02 | Gerenciar estoque de hemocomponentes | Pronto |
| HU03 | Criar requisição de sangue | Pronto |
| HU04 | Visualizar e acompanhar requisições | Pronto |
| HU05 | Aceitar ou recusar requisições | Pronto |
| HU06 | Selecionar bolsas compatíveis | Pronto |
| HU07 | Planejar rota de distribuição | Pronto |
| HU08 | Monitorar transporte em tempo real | Pronto |
| HU09 | Dashboard de indicadores | Pronto |

Ver detalhes completos em [`docs/historias.md`](./docs/historias.md).

---

## Dúvidas comuns

### `permission denied while trying to connect to the docker API` (Linux)
Seu usuário não está no grupo `docker`:
```bash
sudo usermod -aG docker $USER
newgrp docker
```

### A aplicação não abre no navegador
Confirme que:
- Backend está rodando (`Started BackendApplication` no terminal 1)
- Frontend está rodando (você vê `VITE v8.X.X ready in XXX ms` no terminal 2)
- Abra exatamente `http://localhost:8081/` (não é `localhost:8080`)
- Se ficar branco ou der erro 404, aguarde alguns segundos e recarregue (F5)

### Aparecem erros de CORS
O CORS está configurado no backend (`config/WebConfig.java`). As origens liberadas vêm da variável `CORS_ALLOWED_ORIGINS` (separadas por vírgula); sem ela, valem `localhost:8081`, `5173` e `3000`. Se o frontend rodou em outra porta, o CORS bloqueia.

### Backend não sobe: `Could not resolve placeholder 'JWT_SECRET'`
Falta o `backend/.env`, ou ele está sem a variável. Volte ao passo 2 — a
aplicação não sobe sem um segredo para assinar os tokens.

### Não consigo aprovar nenhuma instituição
O usuário que aprova é criado na **primeira subida** em que `ADMIN_EMAIL` e
`ADMIN_SENHA` existam no `.env`. Procure no log da subida por
`ADMIN_SISTEMA criado para ...`. Se aparecer o aviso de que as variáveis não
foram configuradas, preencha e reinicie.

### Backend não compila
Confirme que:
- `java -version` mostra 21 ou maior
- Você está dentro da pasta `backend/` quando roda `./mvnw spring-boot:run`
- Primeira execução demora (baixa dependências da internet)

### "mvnw: Permission denied" (macOS/Linux)
Rode:
```bash
chmod +x mvnw
./mvnw spring-boot:run
```

### Frontend não instala dependências
Se `npm install` der erro:
```bash
rm -rf node_modules package-lock.json
npm install
```

### Frontend fica branco ou não carrega
O Vite leva alguns segundos no build inicial. Aguarde e recarregue (F5). Se continuar branco, abra o DevTools (F12) e veja a aba Console.

### Caí no login e não consigo entrar em nenhum painel
É o comportamento esperado: `/hospital` e `/hemocentro` exigem sessão, e a instituição precisa estar aprovada. Siga o passo 5 do guia acima.

---

## Testando a API

Use **Insomnia** ou **Postman** (o processo é o mesmo) ou **`curl`**. Só
`POST /auth/login` e `POST /instituicoes` são públicas; o resto responde `401`
sem token.

**1. Obtenha um token:**

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "seu@email.com", "senha": "suasenha"}'
```

Resposta: `{ "token": "eyJ...", "expiraEm": "..." }`.

**2. Mande o token nas demais chamadas.** No Insomnia/Postman, aba
**Auth**/**Authorization** → **Bearer Token**. No `curl`:

```bash
curl http://localhost:8080/auth/me -H "Authorization: Bearer eyJ..."
```

O token vale 8 horas. Os erros saem em `application/problem+json`, com `type`,
`title` e `detail` — a lista completa está no
[contrato da API](./docs/api/contrato-api.md).

O roteiro completo (cadastro → login → bloqueio → aprovação, com o status
esperado de cada chamada) e a configuração passo a passo do Insomnia/Postman
estão em [`docs/como-rodar.md`](./docs/como-rodar.md#4-testar-a-api).

---

## Desafio do PI: Container, TDD e Deploy

Entrega da disciplina de Infraestrutura de Software (Unidade 2). Detalhes completos, story map, tabela de decisões e evidências em **[`docs/desafio-pi.md`](./docs/desafio-pi.md)**.

- **Aplicação (frontend):** https://hemotrack-nrbm.onrender.com
- **URL pública (API):** https://hemotrack-api-3ns9.onrender.com — verificação em [`/health`](https://hemotrack-api-3ns9.onrender.com/health)
- **Evidências:** [`docs/evidencias/`](./docs/evidencias/)

### Integrantes

Ver [Desenvolvido por](#desenvolvido-por).

### Como rodar

`docker compose up -d --build` sobe Postgres, API e frontend do zero. Ver [Jeito rápido: Docker Compose](#jeito-rápido-docker-compose).

### Testes

`cd backend && ./mvnw test`. Três níveis: **unitário** (JUnit 5 + Mockito, regras de cada service), **integração** (Spring + H2 em memória: gravação via `@Transactional` e constraint de CNPJ) e **aceitação** (HTTP real, um cenário Dado/Quando/Então por história: HU01, HU03 e HU05). Três regras novas foram feitas com TDD, com commits `test:` antes de `feat:`. Story map, tarefas e o que ficou sem teste: [Testes](./docs/desafio-pi.md#testes).

### Pipeline e deploy

GitHub Actions: **build -> testes -> imagem Docker -> deploy no Render** (API e frontend). O deploy só roda em push na `main` com tudo verde; a `main` é protegida (GitHub Flow: PR com checks obrigatórios). Segredos no GitHub Secrets e nas variáveis do Render. Rollback pelo painel do Render ou com `git revert`. Ver [Pipeline e deploy](./docs/desafio-pi.md#pipeline-e-deploy) e [`docs/deploy.md`](./docs/deploy.md).

### Decisões

Imagem base, multi-stage, volume, rede do Compose, fluxo de branch, CI/CD, provedor e segredos: [tabela de decisões](./docs/desafio-pi.md#decisões).

### Uso de IA

Claude (Anthropic) usado e declarado; a IA rascunhou, o grupo executou, revisou e assina. Prompts principais e como validamos: [Uso de IA](./docs/desafio-pi.md#uso-de-ia).

---

## Desenvolvido por

| Nome completo | E-mail (CESAR School) | Papel |
|---|---|---|
| Lucas Bonfim Gomes | lbg2@cesar.school | Integrante |
| Lucas Moreira de Carvalho | lmc4@cesar.school | Integrante |
| Lucas Guilherme Pinheiro Valença Barbosa  | lgpvb@cesar.school | Integrante |
| Raysa Costa Queiroz | rcq@cesar.school | Integrante |
| Rodrigo Morais Silvestri de Castro Montenegro | rmscm@cesar.school | Integrante |
| Pablo Tamborini Nogueira | ptn@cesar.school | Líder Técnico |
| Miguel Duarte de Barros | mdb@cesar.school | Integrante |
| Gabriel Cavalcante Barros de Oliveira  | gcbo@cesar.school | Integrante |
---

## Próximas etapas

- Estoque: descarte de bolsa (`PATCH`), filtros e paginação
- Calcular no back os gráficos ainda ilustrativos dos Indicadores (saídas por dia, tempo de atendimento)
- Gravar o veículo escolhido no despacho (hoje só aparece no front)

Para detalhes de cada história, ver [`docs/historias.md`](./docs/historias.md).
