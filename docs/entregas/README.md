# Entregas acadêmicas

O HemoTrack é o Projeto Integrador do 3º período de Análise e Desenvolvimento de Sistemas da CESAR School (2026.2). O mesmo sistema recebeu entregas de cinco disciplinas. Este documento reúne cada uma delas, com os vídeos, relatórios e evidências.

Para conhecer o projeto em si, comece pelo [README](../../README.md).

| Disciplina | Entregas |
|---|---|
| [Programação Orientada a Objetos](#programação-orientada-a-objetos) | Entregas 01 a 04 (histórias, protótipo e sistema) |
| [Infraestrutura de Software](#infraestrutura-de-software) | Paralelismo; container, TDD e deploy; arquitetura; refatoração DDD |
| [Infraestrutura de Comunicação](#infraestrutura-de-comunicação) | Observabilidade |
| [Algoritmos e Estruturas de Dados](#algoritmos-e-estruturas-de-dados) | Estruturas e algoritmos em C e Java |
| [Estatística e Probabilidade](#estatística-e-probabilidade) | Dados sintéticos, medidas descritivas e painel |

---

## Programação Orientada a Objetos

Critérios de aceite de todas as histórias em [`historias.md`](../historias.md).

### Entrega 01 (31/08): histórias e protótipo

- [Protótipo Lo-Fi no Figma](https://www.figma.com/proto/o33X78ZoRifSqpQZyOuI2U/Hemotrack---Prototipo-LOFI?node-id=21-9&p=f&t=jxS6u0a4MgkJWZHt-1&scaling=min-zoom&content-scaling=fixed&page-id=0%3A1&starting-point-node-id=21%3A9)
- [Screencast navegando o protótipo](https://www.youtube.com/watch?v=_Mo2xrN9wh8)

### Entrega 02 (21/09): requisições do hospital

[![Tela do HemoTrack na Entrega 02](../../assets/Image_Hemotrack.png)](https://www.youtube.com/watch?v=YCow7kq3mf8)

- [Screencast do sistema](https://www.youtube.com/watch?v=YCow7kq3mf8)
- **HU03, criar requisição:** o hospital informa componente, tipo sanguíneo, quantidade e prioridade, e a solicitação é registrada como "Pendente".
- **HU04, acompanhar requisições:** o hospital vê as próprias requisições, os detalhes e a mudança de status.

<details>
<summary>Issue tracker da Entrega 02</summary>

![Issue tracker da Entrega 02](https://github.com/user-attachments/assets/fec3d16d-8371-4d1d-8af8-9e89f02d6f46)

</details>

### Entrega 03 (19/10): cadastro, acesso e análise

[![Tela de cadastro na Entrega 03](../../assets/cadastro_e3-poo-imagem.png)](https://www.youtube.com/watch?v=iB-88JZbX7M)

- [Screencast do sistema](https://www.youtube.com/watch?v=iB-88JZbX7M)
- **HU01, cadastro e acesso:** a instituição se cadastra, o administrador do HemoTrack aprova e cada perfil entra no seu ambiente. O CNPJ duplicado não aparece no vídeo, mas está implementado e coberto por `CadastroServiceTest`.
- **HU05, aceitar ou recusar requisições:** o hemocentro aceita o que consegue atender ou recusa informando o motivo, e o hospital acompanha a decisão.

### Entrega 04 (09/11): estoque, distribuição e indicadores

[![Screencast da Entrega 04](https://img.youtube.com/vi/TF_ChrQ34rE/maxresdefault.jpg)](https://www.youtube.com/watch?v=TF_ChrQ34rE)

- [Screencast do sistema](https://www.youtube.com/watch?v=TF_ChrQ34rE)
- [Screencast da explicação do código](https://www.youtube.com/watch?v=ZjZrRQ9FFD0)
- **HU02, estoque:** cadastro de bolsas e consulta por situação (Disponível, Reservada, Utilizada, Vencida).
- **HU06, bolsas compatíveis:** seleção por compatibilidade ABO/Rh, com a validade mais próxima primeiro (FEFO), e reserva.
- **HU07, planejar a distribuição:** rota entre o hemocentro e o hospital sobre um grafo simplificado.
- **HU08, monitorar o transporte:** localização e temperatura simuladas, com alerta fora da faixa da cadeia fria, até a entrega.
- **HU09, indicadores:** painel de estoque, vencimentos, requisições e demanda.

<details>
<summary>Issue tracker da Entrega 04</summary>

![Issue tracker da Entrega 04](../../assets/print-issues-entrega-4-poo.png)

</details>

---

## Infraestrutura de Software

### Unidade 1: processamento paralelo

Cruzamento de requisições com o estoque, comparando a versão sequencial com 2, 4 e 8 threads e com virtual threads.

- [Relatório](./infraestrutura-de-software/paralelismo.md)
- Medições brutas: [100 mil registros](./infraestrutura-de-software/benchmark-100000.json) e [1 milhão de registros](./infraestrutura-de-software/benchmark-1000000.json)

### Unidade 2, Parte 1: container, TDD e deploy

- [Documento da entrega](./infraestrutura-de-software/container-tdd-deploy.md): testes, story map, pipeline, decisões e uso de IA
- Evidências: arquivos `e1-*`, `e2-*`, `e3-*` e `ciclo-red-green.png` em [`evidencias/`](./infraestrutura-de-software/evidencias/)

### Unidade 2, Parte 2 (24/11): planejamento da arquitetura

- [Índice dos artefatos](../arquitetura/README.md): mapa de contextos, ADRs, cenários, orçamento e medição

### Unidade 2, Parte 3 (01/12): refatoração DDD

- [Documento da refatoração](../arquitetura/refatoracao-ddd.md): contextos, agregados, testes, diferenças em relação ao planejamento e uso de IA
- [Spec da alocação de bolsas](../../specs/requisicao/alocar-bolsa-compativel/spec.md)
- Evidências: arquivos `p3-*` em [`evidencias/`](./infraestrutura-de-software/evidencias/)

---

## Infraestrutura de Comunicação

### Observabilidade (27/11)

Métricas, logs e traces do backend com Prometheus, Grafana, Loki e Tempo.

- [Como executar e validar](../observabilidade.md)
- [Relatório em PDF](./infraestrutura-de-comunicacao/relatorio.pdf)
- [Guia de apresentação](./infraestrutura-de-comunicacao/guia-apresentacao.md)
- [Evidências](./infraestrutura-de-comunicacao/evidencias/)

---

## Algoritmos e Estruturas de Dados

Estruturas e algoritmos do domínio em C, em [`estruturas-dominio-c/`](../../estruturas-dominio-c/), com versões em Java no backend. `make test`, dentro da pasta, roda os testes em C.

- **Unidade 1:** lista de estoque e fila de requisições ([explicação](./estruturas-de-dados/estruturas-dominio.md), [código em C](../../estruturas-dominio-c/1-unidade/))
- **Unidade 2:** estoque FEFO, índice hash, compatibilidade ABO/Rh por matriz, grafo de transporte com Dijkstra, rota pelo vizinho mais próximo, histórico de operações em pilha e alocação integrada

---

## Estatística e Probabilidade

### Unidade 1

- [Relatório](./estatistica/relatorio-unidade1.md), também em [PDF](./estatistica/relatorio-unidade1.pdf)
- [Indicadores](./estatistica/indicadores.md), [dados sintéticos](./estatistica/dados-sinteticos.md) e [medidas descritivas](./estatistica/medidas-descritivas.md)
- [Painel de indicadores](./estatistica/painel-indicadores.html) (baixe e abra no navegador)
- [Código e dados](../../estatistica/)
