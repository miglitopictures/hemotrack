# Observabilidade

O Docker Compose sobe, junto com o sistema, uma stack que reúne métricas, logs e traces do backend: Prometheus, Grafana, Loki, Tempo, Alloy, Node Exporter e cAdvisor. Os traces só ficam ligados no perfil `observabilidade`, que o Compose ativa; em produção, no Render, eles seguem desligados.

O envio opcional de métricas ao Grafana Cloud é outra integração, descrita em [`telemetria.md`](./telemetria.md). Relatório, evidências e guia de apresentação da disciplina estão em [Entregas acadêmicas](./entregas/README.md#infraestrutura-de-comunicação).

## Subir

Configure o `.env` como no [guia de execução](./como-rodar.md#12-configurar-e-subir) e rode, na raiz do repositório:

```sh
docker compose up -d --build
docker compose ps
docker compose logs --tail=20 carga
```

O primeiro build baixa imagens e dependências e roda os testes Java. A carga sintética só começa depois que a API fica `healthy`.

| Serviço | Endereço | Acesso |
|---|---|---|
| Grafana | http://localhost:3000 | login definido no `.env` |
| Sistema | http://localhost:8081 | só nesta máquina |
| API | http://localhost:8080 | JWT; só nesta máquina |
| Actuator | http://api:8082/actuator/prometheus | rede Docker |
| Prometheus | http://prometheus:9090 | rede Docker |
| Node Exporter | http://node-exporter:9100/metrics | rede Docker |
| cAdvisor | http://cadvisor:8080/metrics | rede Docker |
| Loki | http://loki:3100 | rede Docker |
| Tempo | http://tempo:3200 (OTLP HTTP na 4318) | rede Docker |

Os nomes `api`, `prometheus`, `loki` e `tempo` só existem dentro da rede do Docker, não no navegador. Grafana, API e frontend respondem apenas em `127.0.0.1`. A porta pública da API bloqueia `/actuator/**`. Não publique as portas 8082, 9090, 3100 e 3200.

## Arquitetura e fluxos

```mermaid
flowchart LR
  C[Carga sintética] -->|HTTP + JWT :8080| A[API Spring Boot]
  A -->|SQL :5432| DB[(Postgres)]
  P[Prometheus :9090] -->|scrape :8082| A
  P -->|scrape :9100| N[Node Exporter]
  P -->|scrape :8080| D[cAdvisor]
  P -->|scrape próprio| P
  A -->|JSON em volume| AL[Alloy]
  AL -->|push :3100| L[Loki]
  A -->|OTLP HTTP :4318| T[Tempo]
  G[Grafana :3000] --> P
  G --> L
  G --> T
```

- **Métricas:** o Prometheus consulta a API, o Node Exporter e o cAdvisor.
- **Logs:** a API grava JSON num volume; o Alloy lê esse volume, só para leitura, e envia ao Loki com `application="hemotrack-backend"`.
- **Traces:** o Spring envia direto ao Tempo por OTLP, com 100% de amostragem. Consultas de serviço e banco aparecem como spans filhos do span HTTP.
- **Correlação:** o `traceId` do log abre, no Grafana, o trace correspondente.

No Docker Desktop, Node Exporter e cAdvisor medem a **VM Linux do Docker**, não o macOS ou o Windows inteiro.

## Dashboards e consultas

No Grafana, abra **Dashboards → HemoTrack**. Os dois painéis são provisionados automaticamente a partir de `grafana/dashboards/`: aplicação e infraestrutura. Espere 1 a 2 minutos depois de subir para as consultas com `rate()` terem amostras.

Em **Explore**, com o data source **Prometheus**:

```promql
up
sum by (uri) (rate(http_server_requests_seconds_count{application="hemotrack-backend"}[1m]))
hemotrack_requisicoes_criadas_total{application="hemotrack-backend"}
```

Os quatro alvos devem retornar `up=1`.

Com o data source **Loki**:

```logql
{application="hemotrack-backend"}
{application="hemotrack-backend"} | json | level="WARN"
{application="hemotrack-backend"} | json | traceId != ""
```

Expanda um log de `TelemetriaService` e clique em **Abrir trace no Tempo** para ver o caminho por HTTP, serviço e banco. A carga gera de propósito um erro 404, que aparece como WARN.

## Métricas de negócio

| Nome Micrometer | Nome Prometheus | Tipo | Significado |
|---|---|---|---|
| `hemotrack.requisicoes.criadas` | `hemotrack_requisicoes_criadas_total` | Counter | requisições criadas com sucesso desde que a JVM subiu |
| `hemotrack.requisicoes.consulta` | `hemotrack_requisicoes_consulta_seconds_*` | Timer | duração e quantidade das consultas de requisições, incluindo erros |

O contador zera quando a JVM reinicia: ele não representa o total histórico do banco. As tags não incluem IDs, e-mails nem tokens. O código está em `TelemetriaService.java` e `RequisicaoService.java`.

## Carga e validação

O `scripts/carga.py` roda sozinho no Compose. Ele cadastra e aprova uma instituição pelo fluxo real, lista requisições a cada 2 segundos, consulta um ID inexistente e, mais ou menos a cada minuto, cria e exclui uma requisição. Não aponte esse script para a API de produção.

Para conferir a stack inteira, espere alguns minutos e rode:

```sh
docker compose exec -T carga python /scripts/verificar.py
```

A saída é um JSON com os quatro alvos no ar, logs com `traceId`, um trace com vários spans e o contador de negócio maior que zero.

## Acesso remoto (opcional)

O perfil `remoto` publica só o Grafana, por um túnel HTTPS temporário:

```sh
docker compose --profile remoto up -d tunnel
docker compose logs tunnel          # mostra a URL trycloudflare.com
docker compose --profile remoto stop tunnel
```

A URL pode mudar a cada reinício. Compartilhe só um usuário com papel **Viewer**: ele usa o Explore, mas não salva dashboards nem administra o Grafana. O `python3 scripts/criar_viewer.py` cria o usuário `professor`, com senha aleatória, e grava as credenciais em `docs/acesso-professor.local.txt`, que o Git ignora.

## Parar

| Comando | Efeito |
|---|---|
| `docker compose stop` | pausa; `up -d` retoma |
| `docker compose down` | remove containers e rede, preserva os dados |
| `docker compose down -v` | apaga também o banco, os dashboards salvos e o histórico |

## Compatibilidade do cAdvisor

A imagem usada é `ghcr.io/google/cadvisor:0.60.4`, com suporte ao Docker 29. Ela procura o containerd em `/run/containerd/containerd.sock`, pelo mount `/rootfs`. Se o seu Linux usar outro local, defina no `.env` o caminho visto de dentro do container, por exemplo:

```properties
CADVISOR_CONTAINERD_SOCKET=/rootfs/run/docker/containerd/containerd.sock
```

O cAdvisor é o único serviço da stack que monta o socket do Docker.

## Referências

- [Tracing no Spring Boot 4.1](https://docs.spring.io/spring-boot/4.1/reference/actuator/tracing.html)
- [Data source do Loki no Grafana](https://grafana.com/docs/grafana/latest/datasources/loki/configure/)
- [Configuração do Tempo](https://grafana.com/docs/tempo/latest/configuration/)
