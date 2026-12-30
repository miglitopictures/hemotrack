# HemoTrack — Contrato API v1.0

Fonte: Entidades e enums em [`dominio.md`](./dominio.md).

**Prefixo de todas as rotas:** `/api/v1`

---

## Visão macro

Todos os endpoints do nossa API. O detalhamento de cada rota (body, exemplos, cada código de resposta) está nas seções seguintes.

### `/auth`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| POST | `/auth/login` | Autentica `Usuario` e devolve token JWT. Claims: `usuarioId`, `instituicaoId`, `papel`. | Não | `{email, senha}` | `{token, expiraEm}` | 200, 400, 401 |
| GET | `/auth/me` | Retorna o `Usuario` autenticado, sua `Instituicao` e seu papel. | Autenticado | — | `{UsuarioResponse}` | 200 |

### `/instituicoes`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| POST | `/instituicoes` | Cadastra `Instituicao` e `Usuario` administrador inicial em uma única transação. A `Instituicao` nasce `PENDENTE_APROVACAO`; o `Usuario` nasce com papel `ADMIN_INSTITUICAO`. | Não | `{instituicao, administrador}` | `{instituicao, administrador}` | 201, 400, 409 |
| GET | `/instituicoes` | Listar `Instituicoes` **aprovadas**. Aceita `?tipo&municipio&page&size`. | Autenticado | — | `[{Instituicao}]` | 200, 403 |
| GET | `/instituicoes/{id}` | Retorna dados da `Instituicao` especificada. | Autenticado | — | `{Instituicao}` | 200, 403, 404 |
| PATCH | `/instituicoes/{id}` | Atualizar dados cadastrais da `Instituicao`. | `ADMIN_INSTITUICAO`, `ADMIN_SISTEMA` | `{razaoSocial, endereco, telefone, …}` | `{Instituicao}` | 200, 400, 403, 404 |
| PATCH | `/instituicoes/{id}/aprovar` | Aprova o cadastro. `status = APROVADA`. Libera as demais rotas para os `Usuarios` dela. | `ADMIN_SISTEMA` | — | `{Instituicao}` | 200, 403, 404, 409 |
| DELETE | `/instituicoes/{id}` | Remove `Instituicao`. `409` se houver `Requisicao` em aberto. | `ADMIN_INSTITUICAO`, `ADMIN_SISTEMA` | — | — | 204, 403, 404, 409 |

### `/instituicoes/{id}/usuarios`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| GET | `/instituicoes/{id}/usuarios` | Lista `Usuarios` da `Instituicao`, ordenados por nome. | Membro, `ADMIN_SISTEMA` | — | `[{UsuarioResponse}]` | 200, 403, 404 |
| POST | `/instituicoes/{id}/usuarios` | Cadastra um `OPERADOR` na `Instituicao`. O papel não é escolhido na entrada. `409` se o e-mail já existir. | `ADMIN_INSTITUICAO` | `{nome, email, senha}` | `{UsuarioResponse}` | 201, 400, 403, 404, 409 |
| GET | `/instituicoes/{id}/usuarios/{uid}` | Retorna dados do `Usuario` especificado. | Dono, `ADMIN_INSTITUICAO`, `ADMIN_SISTEMA` | — | `{UsuarioResponse}` | 200, 403, 404 |
| PATCH | `/instituicoes/{id}/usuarios/{uid}` | Ativa ou desativa um `OPERADOR`. `409` se o alvo não for `OPERADOR`. | `ADMIN_INSTITUICAO` | `{ativo}` | `{UsuarioResponse}` | 200, 400, 403, 404, 409 |

### `/usuarios`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| PATCH | `/usuarios/{id}` | Atualiza os próprios dados. Não altera papel nem `instituicaoId`. | Dono | `{nome, email, senha}` | `{UsuarioResponse}` | 200, 400, 403, 404 |

### `/instituicoes/{id}/estoque`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| GET | `/instituicoes/{id}/estoque` | Retorna estoque de `Hemocomponentes`. Aceita `?tipo&abo&rh&status&page&size`. | Membro | — | `[{Hemocomponente}]` | 200, 403, 404 |
| POST | `/instituicoes/{id}/estoque` | Registrar novo `Hemocomponente` no estoque. `409` se o código da bolsa já existir. | Membro de `HEMOCENTRO` | `{HemocomponenteRequest}` | `{Hemocomponente}` | 201, 400, 403, 404, 409 |
| GET | `/instituicoes/{id}/estoque/{idHemoc}` | Retorna dados do `Hemocomponente` especificado. | Membro | — | `{Hemocomponente}` | 200, 403, 404 |
| PATCH | `/instituicoes/{id}/estoque/{idHemoc}` | Atualiza status do `Hemocomponente` (`DISPONIVEL`, `RESERVADO`, `DESCARTADO`, `TRANSFUNDIDO`). Transições validadas; `409` em transição inválida. | Membro | `{status}` | `{Hemocomponente}` | 200, 400, 403, 404, 409 |
| DELETE | `/instituicoes/{id}/estoque/{idHemoc}` | Remove `Hemocomponente` cadastrado por engano. Descarte usa `PATCH status=DESCARTADO`. | `ADMIN_SISTEMA` | — | — | 204, 403, 404, 409 |

### `/disponibilidade`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| GET | `/disponibilidade` | Contagem agregada de `Hemocomponentes` disponíveis por `Instituicao`. `?tipo&abo&rh&municipio`. | Autenticado | — | `[{instituicaoId, nome, municipio, quantidade}]` | 200, 403 |

### `/hemocomponentes`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| GET | `/hemocomponentes/{id}/historico` | Rastreio do `Hemocomponente`: mudanças de status e de `Instituicao`. | Autenticado | — | `[{data, status, instituicaoId, usuarioId}]` | 200, 403, 404 |

### `/requisicoes`

> **Autorização por instituição (#17).** A instituição de quem chama vem sempre do token, nunca de parâmetro da URL ou do corpo.
> `HOSPITAL` vê e mexe só nas próprias requisições. `HEMOCENTRO` vê as `ABERTA` (para analisar) e as que ele mesmo aceitou ou recusou.
> Requisição que a instituição não pode ver responde `404` (não revela que o id existe). Ação da outra parte (hospital aceitando, hemocentro confirmando recebimento) responde `403`.

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| GET | `/requisicoes` | Listar `Requisicoes`. `HOSPITAL` vê as próprias; `HEMOCENTRO` vê as pendentes e as que aceitou ou recusou. O filtro vem do token (`?hospitalId` não é lido). Aceita `?status&prioridade&page&size`. | Membro de `HOSPITAL`, Membro de `HEMOCENTRO` | — | `[{Requisicao}]` | 200, 403 |
| POST | `/requisicoes` | Criar nova `Requisicao`. `status = ABERTA`. `403` se quem chama não é hospital ou se o `hospitalId` do corpo não é o do token. | Membro de `HOSPITAL` | `{RequisicaoRequest}` | `{Requisicao}` | 201, 400, 403 |
| GET | `/requisicoes/{id}` | Retorna dados da `Requisicao` especificada. `404` se a instituição do token não pode vê-la. | Membro do `HOSPITAL` dono, Membro de `HEMOCENTRO` (abertas e as que decidiu) | — | `{Requisicao}` | 200, 403, 404 |
| PUT | `/requisicoes/{id}` | Atualizar dados da `Requisicao`. `409` se `status != ABERTA`. | Membro do `HOSPITAL` dono | `{prioridade, observacoes}` | `{Requisicao}` | 200, 400, 403, 404, 409 |
| DELETE | `/requisicoes/{id}` | Deletar uma `Requisicao` do sistema. | Membro do `HOSPITAL` dono | — | — | 204, 403, 404, 409 |
| PATCH | `/requisicoes/{id}/cancelar` | Cancela a requisição. `status = CANCELADA`. `409` se já `EM_TRANSITO` ou `ATENDIDA`. | Membro do `HOSPITAL` dono | — | `{Requisicao}` | 200, 403, 404, 409 |
| POST | `/requisicoes/{id}/aceitar` | Aceita a requisição. `status = ACEITA` e define `hemocentroId`. Só aceita se a soma das bolsas compatíveis do hemocentro cobre o volume pedido (#65). `409` se não estiver `ABERTA`; `422` sem estoque compatível suficiente. O hemocentro é o do token (#17). | Membro de `HEMOCENTRO` | — | `{Requisicao}` | 200, 403, 404, 409, 422 |
| POST | `/requisicoes/{id}/recusar` | Recusa a requisição. `status = RECUSADA` e grava o `hemocentroId` de quem recusou (#17). | Membro de `HEMOCENTRO` | `{motivoRecusa}` | `{Requisicao}` | 200, 400, 403, 404, 409 |
| GET | `/requisicoes/{id}/compativeis` | Hemocomponentes do hemocentro que servem para a requisição: mesmo tipo, `DISPONIVEL`, não vencidos e compatíveis em ABO/Rh, ordenados por validade (FEFO). O estoque é o do hemocentro do token (#17). `ABERTA`: para ver o estoque antes de aceitar (#65). `ACEITA`: só o hemocentro que aceitou. `409` em qualquer outro status. | Membro de `HEMOCENTRO` | — | `[{Hemocomponente}]` | 200, 403, 404, 409 |
| PATCH | `/requisicoes/{id}/alocar` | Aloca `Hemocomponentes` do próprio estoque. `status = ALOCADA`; hemocomponentes vão para `RESERVADO`. | Membro do `HEMOCENTRO` dono | `{hemocomponenteIds}` | `{Requisicao}` | 200, 400, 403, 404, 409 |
| GET | `/requisicoes/{id}/rota` | Planeja a distribuição (HU07): origem = hemocentro da requisição, destino = hospital, rota de menor distância no mapa fixo de municípios (Dijkstra). `409` se a requisição não estiver `ALOCADA`. | Membro do `HOSPITAL` dono, Membro do `HEMOCENTRO` que aceitou | — | `{RotaResponse}` | 200, 403, 404, 409, 422 |
| PATCH | `/requisicoes/{id}/enviar` | Despacha o lote. `status = EM_TRANSITO`, grava `dataEnvio` e marca os hemocomponentes como `emTransito`. `409` se não estiver `ALOCADA`. | Membro do `HEMOCENTRO` dono | — | `{Requisicao}` | 200, 403, 404, 409 |
| PATCH | `/requisicoes/{id}/receber` | Confirma recebimento. `status = ATENDIDA`, grava `dataEntrega` e transfere os `Hemocomponentes` para o estoque do `HOSPITAL`. | Membro do `HOSPITAL` dono | — | `{Requisicao}` | 200, 403, 404, 409 |
| GET | `/requisicoes/{id}/monitoramento` | Monitora o transporte (HU08): status, localização e temperatura simuladas, com alerta fora da faixa. `409` se não estiver `EM_TRANSITO`. | Membro do `HOSPITAL` dono, Membro do `HEMOCENTRO` que aceitou | — | `{MonitoramentoResponse}` | 200, 403, 404, 409 |
| GET | `/requisicoes/{id}/bolsas` | Hemocomponentes reservados para a requisição (o lote), em qualquer etapa. | Membro do `HOSPITAL` dono, Membro do `HEMOCENTRO` que aceitou | — | `[{Hemocomponente}]` | 200, 403, 404 |

### `/indicadores`

| Método | Rota | Descrição | Auth | Body | Response | Status |
|---|---|---|---|---|---|---|
| GET | `/indicadores` | Painel da operação (HU09): bolsas disponíveis e vencendo, requisições pendentes, em transporte e entregues, demanda por componente e estoque por tipo sanguíneo. Calculado na hora. | Autenticado | — | `{IndicadoresResponse}` | 200, 401 |

### Shapes citados

| Nome | Formato |
|---|---|
| `UsuarioRequest` | `{nome, email, senha, papel}` — `papel` só é aceito em `POST /instituicoes/{id}/usuarios` |
| `UsuarioResponse` | `{id, nome, email, papel, ativo, instituicaoId}` — nunca inclui `senha` |
| `Instituicao` | `{id, razaoSocial, cnpj, tipo, status, endereco, municipio, telefone}` · `tipo`: `HOSPITAL` \| `HEMOCENTRO` · `status`: `PENDENTE_APROVACAO` \| `APROVADA` |
| `HemocomponenteRequest` | `{codigoBolsa, tipo, abo, rh, dataColeta, dataValidade}` |
| `Hemocomponente` | `{id, codigoBolsa, tipo, abo, rh, dataColeta, dataValidade, status, instituicaoId}` |
| `RotaResponse` | `{requisicaoId, origem: {instituicaoId, instituicao, municipio}, destino: {instituicaoId, instituicao, municipio}, locais, kmAcumulado, distanciaKm}` |
| `MonitoramentoResponse` | `{requisicaoId, status, origem, destino, locais, kmAcumulado, localAtual, proximoLocal, progresso, kmPercorridos, distanciaKm, temperaturaC, faixa: {minC, maxC}, alertaTemperatura, historico: [{instante, temperaturaC}], atualizadoEm}` |
| `IndicadoresResponse` | `{bolsasDisponiveis, bolsasVencendo, diasParaVencimento, requisicoesPendentes, requisicoesEmTransporte, requisicoesEntregues, demandaPorComponente: [{componente, pedidos, atendidos}], estoquePorTipoSanguineo: [{tipo, bolsas}], geradoEm}` |
| `RequisicaoRequest` | `{itens: [{tipo, abo, rh, quantidade}], prioridade, observacoes}` |
| `Requisicao` | `{id, hospitalId, hemocentroId, itens, prioridade, status, observacoes, motivoRecusa, hemocomponenteIds, criadaEm, atualizadaEm}` |

---

## Convenções

### Papéis

| Papel | Quem é |
|---|---|
| `ADMIN_SISTEMA` | operação do próprio HemoTrack |
| `ADMIN_INSTITUICAO` | administra usuários e cadastro da instituição |
| `OPERADOR` | uso do dia a dia |

O papel e o `instituicaoId` vêm do JWT. Não existe `TipoUsuario`: se o usuário age como hospital ou como hemocentro é derivado de `instituicao.tipo`.

O `ADMIN_SISTEMA` é o único usuário **sem** `instituicaoId` — ele pertence à operação do HemoTrack, não a um hospital ou hemocentro. O token dele não carrega a claim `instituicaoId`, o `GET /auth/me` devolve `instituicao: null`, e ele recebe `403` nas rotas de negócio: administrar não é operar.

O primeiro `ADMIN_SISTEMA` não nasce por nenhuma rota. Ele é criado na subida da aplicação a partir das variáveis `ADMIN_EMAIL` e `ADMIN_SENHA`, e apenas se ainda não existir nenhum — uma rota pública capaz de criar admin do sistema seria o próprio buraco que a aprovação existe para fechar.

### Qualificadores de `@caller`

| Termo | Significado |
|---|---|
| `PUBLICO` | sem token |
| `AUTENTICADO` | logado **e** vinculado a instituição `APROVADA` |
| `MEMBRO` | autenticado cujo `instituicaoId` = `{id}` da rota |
| `DONO` | autenticado cujo `usuarioId` = `{id}`/`{uid}` da rota |

### Respostas omitidas linha a linha

| Código | Quando |
|---|---|
| `401` | token ausente, inválido ou expirado — qualquer rota autenticada |
| `403` | papel insuficiente, ou instituição ainda `PENDENTE_APROVACAO` tentando usar rota de negócio |

### Erros

`Content-Type: application/problem+json`

```json
{
    "type": "https://hemotrack.dev/erros/cnpj-duplicado",
    "title": "CNPJ já cadastrado",
    "status": 409,
    "detail": "Já existe instituição com o CNPJ 12.345.678/0001-90.",
    "instance": "/api/v1/instituicoes"
}
```

`400` de validação acrescenta `errors`: `[{ "campo": "...", "mensagem": "..." }]`.

### Paginação

Rotas de listagem aceitam `?page` (default `0`) e `?size` (default `20`, máx `100`).

### Tipos de erro emitidos

O campo `type` é um identificador estável, não um endereço a ser acessado. Clientes devem compará-lo com string fixa; a documentação de cada tipo é esta tabela.

| `type` | Status | Quando |
|---|---|---|
| `.../cnpj-duplicado` | `409` | CNPJ já cadastrado |
| `.../email-em-uso` | `409` | e-mail já cadastrado |
| `.../instituicao-ja-aprovada` | `409` | aprovar instituição que já estava aprovada |
| `.../conflito-de-dados` | `409` | constraint do banco (corrida entre requisições) |
| `.../instituicao-nao-encontrada` | `404` | id inexistente em rota de instituição |
| `.../validacao` | `400` | falha de validação; traz o array `errors` |
| `.../credenciais-invalidas` | `401` | login recusado |
| `.../nao-autenticado` | `401` | token ausente, inválido ou expirado |
| `.../acesso-negado` | `403` | papel insuficiente ou instituição não aprovada |

Prefixo de todos: `https://hemotrack.dev/erros/`.

### Estado da implementação

O que está no ar e onde o código diverge deste documento.

| Item | Situação |
|---|---|
| Prefixo `/api/v1` | **Não implementado.** As rotas respondem na raiz (`/auth/login`, `/instituicoes`). Os exemplos de `instance` abaixo ainda mostram o prefixo. |
| Paginação (`?page`, `?size`) | **Não implementada.** As listagens devolvem tudo. |
| CNPJ | Gravado **normalizado**, só com dígitos, para que `12.345.678/0001-90` e `12345678000190` colidam na constraint `unique`. As respostas devolvem os dígitos; formatar é responsabilidade do cliente. |
| Revogação de token | **Existe.** O `JwtAuthFilter` carrega o usuário do banco a cada requisição: desativado ou inexistente não autentica, e a resposta é `401`. Custa uma consulta por chave primária em toda requisição autenticada. Reativar devolve o acesso ao mesmo token, se ele ainda não expirou — é o oposto de uma lista de bloqueio, onde o token ficaria queimado. |
| Conteúdo do token | O JWT carrega `usuarioId`, `papel` e `instituicaoId`, mas **a fonte de verdade é o banco**: papel e vínculo são lidos na entidade a cada requisição, pelo mesmo motivo do status da instituição. As claims ficam para depuração e para o cliente. |
| Status da instituição | **Não** vai no token, de propósito: muda quando a operação aprova, e o token viveria horas desatualizado. É lido do banco a cada requisição de negócio — por isso a aprovação passa a valer na hora, sem novo login. |
| Filtros de membros (`?papel`, `?ativo`) | **Não implementados.** `GET /instituicoes/{id}/usuarios` devolve todos, ordenados por nome. |
| `GET /instituicoes/{id}/usuarios/{uid}` | **Pendente.** A listagem já traz tudo que o front consome. |
| Token no cliente | O front guarda o JWT em `localStorage`, legível por qualquer JavaScript da página. Um XSS levaria o token junto; a mitigação real seria cookie `httpOnly`. |

Rotas implementadas até aqui:

- **Auth:** `POST /auth/login`, `GET /auth/me`
- **Instituições:** `POST /instituicoes`, `GET /instituicoes`, `PATCH /instituicoes/{id}/aprovar`
- **Membros:** `GET /instituicoes/{id}/usuarios`, `POST /instituicoes/{id}/usuarios`, `PATCH /instituicoes/{id}/usuarios/{uid}`
- **Estoque:** `GET /instituicoes/{id}/estoque`, `POST /instituicoes/{id}/estoque`
- **Requisições:** `GET /requisicoes`, `POST /requisicoes`, `GET /requisicoes/{id}`, `PUT /requisicoes/{id}`, `DELETE /requisicoes/{id}`, `POST /requisicoes/{id}/aceitar`, `POST /requisicoes/{id}/recusar`, `GET /requisicoes/{id}/compativeis`, `PATCH /requisicoes/{id}/alocar`, `GET /requisicoes/{id}/rota`, `PATCH /requisicoes/{id}/enviar`, `PATCH /requisicoes/{id}/receber`, `GET /requisicoes/{id}/monitoramento`, `GET /requisicoes/{id}/bolsas`
- **Indicadores:** `GET /indicadores`

Especificadas e ainda pendentes: `GET`/`PATCH`/`DELETE /instituicoes/{id}`, `GET /instituicoes/{id}/usuarios/{uid}`, `PATCH /usuarios/{id}`, `GET`/`PATCH`/`DELETE /instituicoes/{id}/estoque/{idHemoc}`, `GET /disponibilidade`, `GET /hemocomponentes/{id}/historico`, `PATCH /requisicoes/{id}/cancelar`.

Fora deste contrato: `GET /relatorio/benchmark` e `POST /relatorio`, usados no relatório de paralelismo de SO (`docs/entregas/infraestrutura-de-software/paralelismo.md`).

---

## `/auth`

Autenticação por JWT. Claims do token: `usuarioId`, `instituicaoId`, `papel`.

### **POST** `/auth/login`
Autentica um usuário e devolve o token.

**@caller** `PUBLICO`
#### `body`
```json
{
    "email": "miguel@hemope.gov.br",
    "senha": "senhaEmTextoPuro"
}
```
#### `200` - HttpStatus.OK
**@retorna** token e expiração
```json
{
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiraEm": "2026-09-15T21:00:00Z"
}
```
#### `400` - HttpStatus.BAD_REQUEST
`email` ou `senha` ausentes ou malformados
#### `401` - HttpStatus.UNAUTHORIZED
credenciais não conferem, ou usuário `ativo = false`

---

### **GET** `/auth/me`
Retorna o usuário autenticado, com seu papel e vínculo institucional. É como o front descobre se está operando como hospital ou hemocentro.

**@caller** `AUTENTICADO`
#### `200` - HttpStatus.OK
**@retorna** `UsuarioResponse` + a instituição resolvida
```json
{
    "id": 1,
    "nome": "Miguel Duarte",
    "email": "miguel@hemope.gov.br",
    "papel": "ADMIN_INSTITUICAO",
    "ativo": true,
    "instituicaoId": 20,
    "instituicao": {
        "id": 20,
        "razaoSocial": "Hemocentro de Pernambuco",
        "cnpj": "12.345.678/0001-90",
        "tipo": "HEMOCENTRO",
        "status": "APROVADA",
        "municipio": "Recife"
    }
}
```

> Única rota autenticada que responde mesmo com instituição `PENDENTE_APROVACAO` — é como o front sabe que precisa mostrar a tela de "aguardando aprovação".

---

## `/instituicoes`

Cadastro, aprovação e dados das instituições (HU01).

### **POST** `/instituicoes`
Cadastra a instituição e seu usuário administrador **em uma única transação**. A instituição nasce `PENDENTE_APROVACAO` e o usuário nasce `ADMIN_INSTITUICAO`.

**@caller** `PUBLICO`
#### `body`
```json
{
    "instituicao": {
        "razaoSocial": "Hemocentro de Pernambuco",
        "cnpj": "12.345.678/0001-90",
        "tipo": "HEMOCENTRO",
        "endereco": "Rua Joaquim Nabuco, 171",
        "municipio": "Recife",
        "telefone": "(81) 3182-4600"
    },
    "administrador": {
        "nome": "Miguel Duarte",
        "email": "miguel@hemope.gov.br",
        "senha": "senhaEmTextoPuro"
    }
}
```
#### `201` - HttpStatus.CREATED
**@retorna** `Location: /api/v1/instituicoes/{id}` + o par criado
```json
{
    "instituicao": {
        "id": 20,
        "razaoSocial": "Hemocentro de Pernambuco",
        "cnpj": "12.345.678/0001-90",
        "tipo": "HEMOCENTRO",
        "status": "PENDENTE_APROVACAO",
        "endereco": "Rua Joaquim Nabuco, 171",
        "municipio": "Recife",
        "telefone": "(81) 3182-4600"
    },
    "administrador": {
        "id": 1,
        "nome": "Miguel Duarte",
        "email": "miguel@hemope.gov.br",
        "papel": "ADMIN_INSTITUICAO",
        "ativo": true,
        "instituicaoId": 20
    }
}
```
#### `400` - HttpStatus.BAD_REQUEST
campos obrigatórios ausentes ou inválidos
#### `409` - HttpStatus.CONFLICT
CNPJ já cadastrado (HU01, cenário 2) ou e-mail já em uso

---

### **GET** `/instituicoes`
Lista instituições **aprovadas**. É o que o hospital usa para achar hemocentros.

**@caller** `AUTENTICADO`
#### `query`
`status`, `tipo`, `municipio`, `page`, `size`

Sem `status`, devolve as `APROVADA`. Pedir qualquer outro valor é privilégio do `ADMIN_SISTEMA` — é assim que a operação encontra os cadastros a aprovar (`?status=PENDENTE_APROVACAO`). Para os demais papéis, `403`.

A restrição vive no service, não numa regra de caminho: a URL é a mesma para todos e o que muda é o parâmetro, que as regras de caminho do Spring Security não enxergam.
#### `200` - HttpStatus.OK
**@retorna** array de `Instituicao`
```json
[
    {
        "id": 20,
        "razaoSocial": "Hemocentro de Pernambuco",
        "cnpj": "12.345.678/0001-90",
        "tipo": "HEMOCENTRO",
        "status": "APROVADA",
        "endereco": "Rua Joaquim Nabuco, 171",
        "municipio": "Recife",
        "telefone": "(81) 3182-4600"
    }
]
```

---

### **GET** `/instituicoes/{id}`
Retorna uma instituição.

**@caller** `AUTENTICADO`
#### `200` - HttpStatus.OK
**@retorna** `Instituicao`
#### `404` - HttpStatus.NOT_FOUND
não existe

---

### **PATCH** `/instituicoes/{id}`
Atualiza dados cadastrais. Não altera `tipo`, `cnpj` nem `status`.

**@caller** `ADMIN_INSTITUICAO` (da própria) · `ADMIN_SISTEMA`
#### `body`
```json
{
    "razaoSocial": "Fundação Hemope",
    "endereco": "Rua Joaquim Nabuco, 171 — Graças",
    "telefone": "(81) 3182-4700"
}
```
#### `200` - HttpStatus.OK
**@retorna** `Instituicao` atualizada
#### `400` - HttpStatus.BAD_REQUEST
campo inválido, ou tentativa de alterar campo imutável
#### `404` - HttpStatus.NOT_FOUND

---

### **PATCH** `/instituicoes/{id}/aprovar`
Aprova o cadastro: `status = APROVADA`. Libera as rotas de negócio para os usuários dela.

**@caller** `ADMIN_SISTEMA`
#### `200` - HttpStatus.OK
**@retorna** `Instituicao` com `status = APROVADA`
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
já estava `APROVADA`

---

### **DELETE** `/instituicoes/{id}`
Remove a instituição.

**@caller** `ADMIN_INSTITUICAO` (da própria) · `ADMIN_SISTEMA`
#### `204` - HttpStatus.NO_CONTENT
removida
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
há requisição em aberto ou estoque não vazio

---

## `/instituicoes/{id}/usuarios`

Gestão de usuários **dentro** de uma instituição. Não existe listagem global de usuários.

### **GET** `/instituicoes/{id}/usuarios`
Lista os usuários da instituição.

**@caller** `MEMBRO` · `ADMIN_SISTEMA`
#### `query`
`papel`, `ativo`, `page`, `size`
#### `200` - HttpStatus.OK
**@retorna** array de `UsuarioResponse` (nunca inclui `senha`), ordenado por `nome` crescente
```json
[
    {
        "id": 1,
        "nome": "Miguel Duarte",
        "email": "miguel@hemope.gov.br",
        "papel": "ADMIN_INSTITUICAO",
        "ativo": true,
        "instituicaoId": 20
    },
    {
        "id": 2,
        "nome": "Pablo Tamborini",
        "email": "pablo@hemope.gov.br",
        "papel": "OPERADOR",
        "ativo": true,
        "instituicaoId": 20
    }
]
```
#### `404` - HttpStatus.NOT_FOUND

---

### **POST** `/instituicoes/{id}/usuarios`
Cadastra um operador na instituição. O corpo **não** traz `papel`: quem chama é o `ADMIN_INSTITUICAO`, e quem nasce é sempre `OPERADOR`, vinculado à instituição da rota.

**@caller** `ADMIN_INSTITUICAO` (da própria)
#### `body`
```json
{
    "nome": "Pablo Tamborini",
    "email": "pablo@hemope.gov.br",
    "senha": "senhaEmTextoPuro"
}
```
#### `201` - HttpStatus.CREATED
**@retorna** `Location: /api/v1/instituicoes/{id}/usuarios/{uid}` + `UsuarioResponse`
#### `400` - HttpStatus.BAD_REQUEST
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
e-mail já cadastrado — o e-mail é único no sistema inteiro, não por instituição, porque é a chave do login

> Nenhum papel é atribuível por esta rota. Promover operador a administrador não existe nesta versão.

---

### **GET** `/instituicoes/{id}/usuarios/{uid}`
Retorna um usuário.

**@caller** `DONO` · `ADMIN_INSTITUICAO` · `ADMIN_SISTEMA`
#### `200` - HttpStatus.OK
**@retorna** `UsuarioResponse`
#### `404` - HttpStatus.NOT_FOUND

---

### **PATCH** `/instituicoes/{id}/usuarios/{uid}`
Ativa ou desativa um operador. Não altera papel, nome, e-mail nem senha — isso é `PATCH /usuarios/{id}`.

**@caller** `ADMIN_INSTITUICAO` (da própria)
#### `body`
```json
{
    "ativo": false
}
```
#### `200` - HttpStatus.OK
**@retorna** `UsuarioResponse`
#### `400` - HttpStatus.BAD_REQUEST
corpo sem o campo `ativo`
#### `404` - HttpStatus.NOT_FOUND
o `{uid}` não existe, **ou** não pertence à instituição `{id}` — os dois casos respondem igual, para não confirmar a existência de usuários de outra instituição
#### `409` - HttpStatus.CONFLICT
o alvo não é `OPERADOR`: o `ADMIN_INSTITUICAO` não pode ser desativado, nem por ele mesmo

> A desativação vale a partir da requisição seguinte. O token de quem foi desativado deixa de autenticar e o login dele passa a responder `401`. Reativar devolve o acesso — inclusive para um token antigo que ainda não expirou.

> Não existe remoção de usuário. O histórico de hemocomponente registra `usuarioId`; apagar a pessoa quebraria a rastreabilidade. Desativar é o substituto.

---

## `/usuarios`

Autogestão. Só existe esta rota fora do escopo institucional.

### **PATCH** `/usuarios/{id}`
Atualiza os próprios dados. Não altera `papel` nem `instituicaoId`.

**@caller** `DONO`
#### `body`
```json
{
    "nome": "Miguel M. Duarte",
    "email": "miguel.duarte@hemope.gov.br",
    "senha": "novaSenhaEmTextoPuro"
}
```
#### `200` - HttpStatus.OK
**@retorna** `UsuarioResponse`
#### `400` - HttpStatus.BAD_REQUEST
#### `404` - HttpStatus.NOT_FOUND

> Alterar `email` para um já existente responde `409`.

---

## `/instituicoes/{id}/estoque`

Estoque de hemocomponentes (HU02). É visão sobre `Hemocomponente.instituicaoId` — hospital também tem estoque, mas só hemocentro cadastra.

> **Implementado (Entrega 04):** `GET` e `POST`. `GET /{idHemoc}`, `PATCH` (descarte) e `DELETE` continuam só no contrato: a HU02 não pede, ficam para depois.
>
> **Situação na tela (`situacao`):** calculada, não gravada. `DISPONIVEL` (e dentro da validade), `RESERVADA` (`RESERVADO`), `UTILIZADA` (`TRANSFUNDIDO`), `VENCIDA` (`DISPONIVEL` com `dataValidade` <= hoje, cenário 3) e `DESCARTADA`. Vencida não aparece em `/compativeis`, então não serve para nova requisição.

### **GET** `/instituicoes/{id}/estoque`
Lista os hemocomponentes da instituição, a validade mais próxima primeiro (FEFO). Filtros por query ainda não implementados.

**@caller** `MEMBRO` da instituição (aprovada) ou `ADMIN_SISTEMA`
#### `200` - HttpStatus.OK
**@retorna** array de `HemocomponenteResponse`
```json
[
    {
        "id": 501,
        "codigoBolsa": "HMP-2026-000501",
        "tipo": "HEMACIAS",
        "abo": "O",
        "rh": "NEGATIVO",
        "volumeMl": 300.0,
        "dataColeta": "2026-11-02",
        "dataValidade": "2026-12-07",
        "status": "DISPONIVEL",
        "situacao": "DISPONIVEL",
        "diasParaVencer": 34,
        "emTransito": false,
        "instituicaoId": 20,
        "requisicaoAlocadaId": null
    }
]
```
#### `403` - HttpStatus.FORBIDDEN
estoque de outra instituição, ou instituição não aprovada
#### `404` - HttpStatus.NOT_FOUND

---

### **POST** `/instituicoes/{id}/estoque`
Registra um novo hemocomponente. Nasce `DISPONIVEL` (HU02, cenário 1).

**@caller** `MEMBRO` de `HEMOCENTRO` (a própria instituição)
#### `body`
```json
{
    "codigoBolsa": "HMP-2026-000501",
    "tipo": "HEMACIAS",
    "abo": "O",
    "rh": "NEGATIVO",
    "dataColeta": "2026-11-02",
    "dataValidade": "2026-12-07",
    "volumeMl": 300
}
```
`volumeMl` é opcional: sem ele, usa o volume padrão do componente (hemácias 300, plasma 200, plaquetas 50, crio 15 mL). O código é gravado sem espaços e em maiúsculas.
#### `201` - HttpStatus.CREATED
**@retorna** `Location` + `HemocomponenteResponse` com `situacao = DISPONIVEL`
#### `400` - HttpStatus.BAD_REQUEST
campo faltando, `dataColeta` no futuro, `dataValidade` anterior à coleta ou bolsa já vencida (`errors[].campo` aponta `dataColeta` / `dataValidade`)
#### `403` - HttpStatus.FORBIDDEN
instituição é `HOSPITAL`, ou estoque de outra instituição
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
`codigoBolsa` já existe

---

### **GET** `/instituicoes/{id}/estoque/{idHemoc}`
Retorna um hemocomponente.

**@caller** `MEMBRO`
#### `200` - HttpStatus.OK
**@retorna** `Hemocomponente`
#### `404` - HttpStatus.NOT_FOUND

---

### **PATCH** `/instituicoes/{id}/estoque/{idHemoc}`
Atualiza o status. Transições validadas.

**@caller** `MEMBRO`
#### `body`
```json
{
    "status": "DESCARTADO"
}
```
#### `200` - HttpStatus.OK
**@retorna** `Hemocomponente` atualizado; grava linha no histórico
#### `400` - HttpStatus.BAD_REQUEST
`status` fora do enum
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
transição inválida — ver a máquina de estados em `dominio.md`

> `DISPONIVEL ⇄ RESERVADO` é feito pelas rotas de requisição, não aqui. Esta rota é para descarte e para o `TRANSFUNDIDO` no hospital.

---

### **DELETE** `/instituicoes/{id}/estoque/{idHemoc}`
Remove hemocomponente cadastrado por engano. **Descarte normal é `PATCH status=DESCARTADO`**, não isto.

**@caller** `ADMIN_SISTEMA`
#### `204` - HttpStatus.NO_CONTENT
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
está `RESERVADO` ou `TRANSFUNDIDO`

---

## `/disponibilidade`

### **GET** `/disponibilidade`
Contagem agregada de hemocomponentes `DISPONIVEL` e não vencidos, por instituição. É como o hospital descobre onde pedir antes de abrir a requisição.

**@caller** `AUTENTICADO`
#### `query`
`tipo`, `abo`, `rh`, `municipio`
#### `200` - HttpStatus.OK
**@retorna** array agregado
```json
[
    {
        "instituicaoId": 20,
        "nome": "Hemocentro de Pernambuco",
        "municipio": "Recife",
        "quantidade": 42
    }
]
```

> Agregado de propósito: não expõe `codigoBolsa` nem validade de estoque alheio.

---

## `/hemocomponentes`

### **GET** `/hemocomponentes/{id}/historico`
Rastreio: toda mudança de status e de instituição, em ordem cronológica.

**@caller** `AUTENTICADO`
#### `200` - HttpStatus.OK
**@retorna** array de eventos
```json
[
    {
        "data": "2026-09-01T09:12:00Z",
        "status": "DISPONIVEL",
        "instituicaoId": 20,
        "usuarioId": 2
    },
    {
        "data": "2026-09-10T14:30:00Z",
        "status": "RESERVADO",
        "instituicaoId": 20,
        "usuarioId": 2
    },
    {
        "data": "2026-09-11T08:05:00Z",
        "status": "RESERVADO",
        "instituicaoId": 31,
        "usuarioId": 7
    }
]
```
#### `404` - HttpStatus.NOT_FOUND

---

## `/requisicoes`

Ciclo de vida da requisição (HU03 a HU08). Só esta família muda `StatusRequisicao`.

### **GET** `/requisicoes`
Lista requisições. `HOSPITAL` vê as próprias; `HEMOCENTRO` vê as pendentes e as que aceitou ou recusou (HU04, HU05).
O filtro vem do token (#17): não existe parâmetro para ver as de outra instituição.

**@caller** `MEMBRO` de `HOSPITAL` · `MEMBRO` de `HEMOCENTRO`
#### `query`
`status`, `prioridade`, `page`, `size`
#### `200` - HttpStatus.OK
**@retorna** array de `Requisicao`

---

### **POST** `/requisicoes`
Cria a requisição. Nasce `ABERTA` — o "Pendente" do HU03.

**@caller** `MEMBRO` de `HOSPITAL`
#### `body`
```json
{
    "itens": [
        { "tipo": "HEMACIAS", "abo": "O", "rh": "NEGATIVO", "quantidade": 3 },
        { "tipo": "PLAQUETAS", "abo": "O", "rh": "NEGATIVO", "quantidade": 1 }
    ],
    "prioridade": "URGENCIA",
    "observacoes": "Cirurgia agendada para 16/09."
}
```
#### `201` - HttpStatus.CREATED
**@retorna** `Location: /api/v1/requisicoes/{id}` + `Requisicao`
```json
{
    "id": 77,
    "hospitalId": 31,
    "hemocentroId": null,
    "itens": [
        { "tipo": "HEMACIAS", "abo": "O", "rh": "NEGATIVO", "quantidade": 3 },
        { "tipo": "PLAQUETAS", "abo": "O", "rh": "NEGATIVO", "quantidade": 1 }
    ],
    "prioridade": "URGENCIA",
    "status": "ABERTA",
    "observacoes": "Cirurgia agendada para 16/09.",
    "motivoRecusa": null,
    "hemocomponenteIds": [],
    "criadaEm": "2026-09-15T12:00:00Z",
    "atualizadaEm": "2026-09-15T12:00:00Z"
}
```
#### `400` - HttpStatus.BAD_REQUEST
`itens` vazio, `quantidade < 1` ou campo obrigatório faltando (HU03, cenário 2)

> O `hospitalId` do body precisa ser o da instituição do token; outro valor responde `403` (#17). `id` e `status` no body são ignorados.

---

### **GET** `/requisicoes/{id}`
Detalhe da requisição (HU04, cenário 2).

**@caller** `MEMBRO` do `HOSPITAL` dono · `MEMBRO` de `HEMOCENTRO` (abertas e as que decidiu)
#### `200` - HttpStatus.OK
**@retorna** `Requisicao`
#### `404` - HttpStatus.NOT_FOUND
também quando a instituição do token não pode ver a requisição (#17)

---

### **PUT** `/requisicoes/{id}`
Atualiza a requisição. Só `prioridade` e `observacoes`.

**@caller** `MEMBRO` do `HOSPITAL` dono
#### `body`
```json
{
    "prioridade": "EMERGENCIA",
    "observacoes": "Antecipada para hoje."
}
```
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` atualizada
#### `400` - HttpStatus.BAD_REQUEST
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
`status != ABERTA`

---

### **POST** `/requisicoes/{id}/aceitar`
Hemocentro assume a requisição: `status = ACEITA` e grava `hemocentroId` (HU05, cenário 2).
Só aceita se o hemocentro "possui condições de atendê-la": a soma do volume das bolsas compatíveis
(mesmo filtro de `/compativeis`) precisa cobrir o volume pedido (#65). O aceite não reserva bolsas;
a reserva é feita no `/alocar` (HU06). O hemocentro que aceita é o do token (#17).

**@caller** `MEMBRO` de `HEMOCENTRO`
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` com `status = ACEITA` e `hemocentroId` preenchido
#### `403` - HttpStatus.FORBIDDEN
quem chama não é hemocentro
#### `404` - HttpStatus.NOT_FOUND
inclui a requisição já aceita ou recusada por outro hemocentro (#17)
#### `409` - HttpStatus.CONFLICT
`status != ABERTA`. O status é conferido antes do estoque.
#### `422` - Unprocessable Entity
`type: .../estoque-insuficiente` — o estoque compatível não cobre o volume pedido. A requisição continua `ABERTA` e pode ser recusada.

---

### **POST** `/requisicoes/{id}/recusar`
Recusa com motivo obrigatório (HU05, cenário 3). Terminal.

**@caller** `MEMBRO` de `HEMOCENTRO`
#### `body`
```json
{
    "motivoRecusa": "Sem estoque de O- para o volume solicitado."
}
```
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` com `status = RECUSADA` e `motivoRecusa` gravado
#### `400` - HttpStatus.BAD_REQUEST
`motivoRecusa` ausente ou em branco
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
`status != ABERTA`

---

### **PATCH** `/requisicoes/{id}/alocar`
Reserva hemocomponentes do próprio estoque (HU06): `status = ALOCADA` e os hemocomponentes vão para `RESERVADO`.

**@caller** `MEMBRO` do `HEMOCENTRO` dono
#### `body`
```json
{
    "hemocomponenteIds": [501, 502, 503, 610]
}
```
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` com `status = ALOCADA` e `hemocomponenteIds` preenchido
#### `400` - HttpStatus.BAD_REQUEST
lista vazia, ou a seleção não fecha a `quantidade` de algum item
#### `404` - HttpStatus.NOT_FOUND
requisição ou algum hemocomponente inexistente
#### `409` - HttpStatus.CONFLICT
`status != ACEITA`; hemocomponente de outra instituição, já `RESERVADO`, vencido ou incompatível com o item

> Sugestão FEFO: `GET /instituicoes/{id}/estoque?tipo&abo&rh&status=DISPONIVEL` já sai ordenado por `dataValidade` crescente. A seleção é explícita — o serviço valida, não escolhe sozinho.

---

### **GET** `/requisicoes/{id}/rota`
Planeja a distribuição (HU07). Origem e destino vêm da própria requisição: o município do hemocentro (`hemocentroId`) e o do hospital (`hospitalId`). A rota é a de menor distância no mapa fixo e simplificado de municípios de Pernambuco (`MapaTransporte`, Dijkstra em `GrafoTransporte`). É calculada na hora e não fica salva.

O município é texto livre no cadastro, então a busca no mapa ignora acentos, maiúsculas e espaços extras; a resposta devolve o nome oficial.

**@caller** membro de instituição aprovada
#### `200` - HttpStatus.OK
**@retorna** `RotaResponse`
```json
{
    "requisicaoId": 42,
    "origem":  { "instituicaoId": 7, "instituicao": "HEMOPE", "municipio": "Recife" },
    "destino": { "instituicaoId": 3, "instituicao": "Hospital Regional do Agreste", "municipio": "Caruaru" },
    "locais": ["Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão", "Gravatá", "Caruaru"],
    "kmAcumulado": [0.0, 18.0, 58.0, 93.0, 143.0],
    "distanciaKm": 143.0
}
```
#### `404` - HttpStatus.NOT_FOUND
requisição, hemocentro ou hospital inexistente
#### `409` - HttpStatus.CONFLICT
`status != ALOCADA` (HU07, cenário 2: só distribui depois que as bolsas foram selecionadas)
#### `422` - HttpStatus.UNPROCESSABLE_CONTENT
município do hemocentro ou do hospital fora do mapa de distribuição; a mensagem informa qual

> Municípios do mapa: Recife, Olinda, Paulista, Igarassu, Jaboatão dos Guararapes, Cabo de Santo Agostinho, Camaragibe, São Lourenço da Mata, Vitória de Santo Antão, Gravatá, Caruaru, Garanhuns, Arcoverde, Serra Talhada, Salgueiro e Petrolina. Distâncias aproximadas em km.

---

### **PATCH** `/requisicoes/{id}/enviar`
Despacha o lote: `status = EM_TRANSITO` (o "Em transporte" do HU04).

**@caller** `MEMBRO` do `HEMOCENTRO` dono
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` com `status = EM_TRANSITO`
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
`status != ALOCADA`

---

### **PATCH** `/requisicoes/{id}/receber`
Hospital confirma o recebimento: `status = ATENDIDA` e os hemocomponentes passam para o estoque do hospital (`instituicaoId` = hospital), mantendo `RESERVADO` até serem transfundidos.

**@caller** `MEMBRO` do `HOSPITAL` dono
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` com `status = ATENDIDA`; grava uma linha de histórico por hemocomponente
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
`status != EM_TRANSITO`

---

### **GET** `/requisicoes/{id}/monitoramento`
Monitora o transporte em andamento (HU08). Nada é salvo: tudo é calculado na hora da consulta.

- **Localização simulada:** o lote anda pela rota da HU07 (`GET /requisicoes/{id}/rota`) a uma velocidade fixa a partir de `dataEnvio` (`hemotrack.simulacao.km-por-minuto`, padrão 10). `localAtual` é o último município da rota já alcançado; `proximoLocal` fica `null` quando o lote chega ao destino. O transporte só termina quando o hospital chama `/receber`.
- **Histórico:** `historico` traz uma leitura por minuto, contando para trás a partir de agora (no máximo 60, a última hora); a última é a leitura atual. Serve o gráfico da cadeia de frio.
- **Temperatura simulada:** a leitura depende só da requisição e do minuto (mesma consulta no mesmo minuto, mesma leitura). Em cerca de 1 a cada 12 minutos sai acima da faixa, para o alerta aparecer.
- **Faixas de transporte** (ANVISA): hemácias 1 a 10 °C; plaquetas 20 a 24 °C; plasma e crioprecipitado -18 °C ou menos (`minC = null`).

**@caller** membro de instituição aprovada
#### `200` - HttpStatus.OK
**@retorna** `MonitoramentoResponse`
```json
{
    "requisicaoId": 42,
    "status": "EM_TRANSITO",
    "origem": "Recife",
    "destino": "Caruaru",
    "locais": ["Recife", "Jaboatão dos Guararapes", "Vitória de Santo Antão", "Gravatá", "Caruaru"],
    "kmAcumulado": [0.0, 18.0, 58.0, 93.0, 143.0],
    "localAtual": "Vitória de Santo Antão",
    "proximoLocal": "Gravatá",
    "progresso": 41,
    "kmPercorridos": 60.0,
    "distanciaKm": 143.0,
    "temperaturaC": 12.5,
    "faixa": { "minC": 1.0, "maxC": 10.0 },
    "alertaTemperatura": true,
    "historico": [
        { "instante": "2026-11-09T12:00:00Z", "temperaturaC": 5.1 },
        { "instante": "2026-11-09T12:01:00Z", "temperaturaC": 4.7 },
        { "instante": "2026-11-09T12:06:00Z", "temperaturaC": 12.5 }
    ],
    "atualizadoEm": "2026-11-09T12:06:00Z"
}
```
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
`status != EM_TRANSITO` (ainda não despachada, ou já entregue)
#### `422` - HttpStatus.UNPROCESSABLE_CONTENT
município do hemocentro ou do hospital fora do mapa (mesma regra da rota)

---

### **PATCH** `/requisicoes/{id}/cancelar`
Cancela a requisição: `status = CANCELADA`. Hemocomponentes já alocados voltam para `DISPONIVEL`.

**@caller** `MEMBRO` do `HOSPITAL` dono
#### `200` - HttpStatus.OK
**@retorna** `Requisicao` com `status = CANCELADA`
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
já `EM_TRANSITO`, `ATENDIDA`, `RECUSADA` ou `CANCELADA`

---

### **DELETE** `/requisicoes/{id}`
Remove a requisição do sistema. Não é caminho de cancelamento.

**@caller** `MEMBRO` do `HOSPITAL` dono (#17)
#### `204` - HttpStatus.NO_CONTENT
#### `404` - HttpStatus.NOT_FOUND
#### `409` - HttpStatus.CONFLICT
há hemocomponente ainda `RESERVADO` para ela

---

### **GET** `/indicadores`
Painel de indicadores da operação (HU09), de todas as instituições. Nada fica salvo: cada `GET` recalcula a partir do banco, então uma requisição nova já aparece na próxima consulta (cenário 2).

- `bolsasDisponiveis`: `DISPONIVEL` e não vencidas.
- `bolsasVencendo`: disponíveis que vencem em até `diasParaVencimento` (7) dias.
- `requisicoesPendentes` / `requisicoesEmTransporte` / `requisicoesEntregues`: `ABERTA` / `EM_TRANSITO` / `ATENDIDA`.
- `demandaPorComponente`: pedidos (todas as requisições) e atendidos (`ATENDIDA`) por componente, do mais pedido para o menos; os 4 componentes sempre aparecem.
- `estoquePorTipoSanguineo`: os 8 tipos, de `A+` a `O-`, inclusive os zerados.

**@caller** qualquer usuário autenticado
#### `200` - HttpStatus.OK
```json
{
    "bolsasDisponiveis": 74,
    "bolsasVencendo": 12,
    "diasParaVencimento": 7,
    "requisicoesPendentes": 5,
    "requisicoesEmTransporte": 2,
    "requisicoesEntregues": 7,
    "demandaPorComponente": [
        { "componente": "HEMACIAS", "pedidos": 12, "atendidos": 4 },
        { "componente": "PLASMA", "pedidos": 4, "atendidos": 2 },
        { "componente": "PLAQUETAS", "pedidos": 3, "atendidos": 1 },
        { "componente": "CRIOPRECIPITADO", "pedidos": 1, "atendidos": 0 }
    ],
    "estoquePorTipoSanguineo": [
        { "tipo": "A+", "bolsas": 25 }, { "tipo": "A-", "bolsas": 6 },
        { "tipo": "B+", "bolsas": 6 },  { "tipo": "B-", "bolsas": 1 },
        { "tipo": "AB+", "bolsas": 2 }, { "tipo": "AB-", "bolsas": 0 },
        { "tipo": "O+", "bolsas": 27 }, { "tipo": "O-", "bolsas": 7 }
    ],
    "geradoEm": "2026-11-09T12:00:00Z"
}
```
#### `401` - HttpStatus.UNAUTHORIZED
sem token

> Dados sintéticos (a HU pede): ver "Dados de demonstração" no README.

---

## Resumo

**36 rotas** em 9 recursos — ver a [visão macro](#visão-macro) no topo.

| Recurso | Rotas |
|---|---|
| `/auth` | 2 |
| `/instituicoes` | 6 |
| `/instituicoes/{id}/usuarios` | 4 |
| `/usuarios` | 1 |
| `/instituicoes/{id}/estoque` | 5 |
| `/disponibilidade` | 1 |
| `/hemocomponentes` | 1 |
| `/requisicoes` | 15 |
| `/indicadores` | 1 |

Delete físico só para `ADMIN_SISTEMA`, e sempre com `409` quando quebraria rastreabilidade — o histórico de hemocomponente é append-only e nunca é apagado. Usuário não tem delete nenhum: o histórico aponta para `usuarioId`, então a saída é desativar.

### Cobertura das HUs

| HU | Coberta por |
|---|---|
| HU01 | `POST /instituicoes`, `POST /auth/login`, `GET /auth/me` |
| HU02 | `GET` e `POST /instituicoes/{id}/estoque` |
| HU03 | `POST /requisicoes` |
| HU04 | `GET /requisicoes`, `GET /requisicoes/{id}` |
| HU05 | `GET /requisicoes?status=ABERTA`, `GET /requisicoes/{id}/compativeis?hemocentroId`, `/aceitar`, `/recusar` |
| HU06 | `GET /instituicoes/{id}/estoque` (filtro + FEFO), `/alocar` |
| HU07 | `GET /requisicoes/{id}/rota` |
| HU08 | `/enviar`, `/receber`, `GET /requisicoes/{id}/monitoramento` |
| HU09 | `GET /indicadores` |

Nenhuma rota do contrato atual foi retirada para cobrir as lacunas: elas entram como acréscimo na Entrega 04.
