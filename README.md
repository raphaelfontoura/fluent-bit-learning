# Fluent Bit Learn Lab

Laboratorio pratico para aprender Fluent Bit com dois servicos Java 17 + Spring Boot 3.

## Arquitetura

- service-a: endpoint `/api/proxy` e heartbeat para gerar logs continuamente.
- service-b: endpoint `/api/message`.
- Fluent Bit: coleta logs dos containers Docker e envia para Loki.
- Loki: armazenamento e indexacao de logs.
- Grafana: visualizacao e consultas de logs.

Fluxo:

1. `service-a` chama `service-b`.
2. Ambos escrevem logs em stdout.
3. Docker grava logs em arquivos json.
4. Fluent Bit faz tail nesses arquivos, enriquece com metadados e envia para Loki.
5. Grafana consulta Loki para explorar os logs.

## Estrutura

- `docker-compose.yml`
- `services/service-a`
- `services/service-b`
- `observability/fluent-bit`
- `observability/loki`
- `observability/grafana`

## Subir o ambiente

Na raiz do projeto:

```bash
docker compose up --build -d
```

Verificar status:

```bash
docker compose ps
```

## Testar comunicacao entre servicos

```bash
curl -s http://localhost:18080/api/proxy | jq
curl -s http://localhost:18081/api/message | jq
```

## Acessos

- service-a: http://localhost:18080/api/proxy
- service-b: http://localhost:18081/api/message
- Loki health: http://localhost:13100/ready
- Fluent Bit metrics: http://localhost:12020
- Grafana: http://localhost:13000 (usuario `admin`, senha `admin`)

## Consultar logs no Grafana

1. Abra Grafana.
2. Entre em Explore.
3. Selecione a fonte de dados Loki.
4. Rode consultas LogQL:

```text
{job="fluent-bit"}
{job="fluent-bit"} |= "service-a"
{job="fluent-bit"} |= "service-b"
```

## Como o Fluent Bit esta configurado

Arquivo principal: `observability/fluent-bit/fluent-bit.conf`.

Pipeline configurado:

1. Input tail
- Lendo `/var/lib/docker/containers/*/*.log`.
- Parser `docker` interpreta o json de log do Docker.

2. Filter parser
- Extrai `container_id` a partir do caminho do arquivo de log do Docker.

3. Sem descarte por servico no agente
- O filtro nao descarta por nome de container nesta versao.
- A separacao por servico e feita via consulta no Loki (exemplo com `|= "service-a"`).

4. Output loki
- Envia para Loki com labels:
  - `job=fluent-bit`
  - `container_id=<id_do_container>`
  - `stream=<stdout|stderr>`

## Conhecimento essencial para implementar e gerenciar Fluent Bit

Para usar Fluent Bit em producao, domine estes pontos:

1. Modelo Input -> Filter -> Output
- Input define fonte dos logs.
- Filter transforma, enriquece, remove ruido e prepara labels.
- Output envia para backend alvo (Loki, OpenSearch, Kafka, etc).

2. Parse e estrutura
- Entender formato dos logs (json, texto, multiline).
- Padronizar logs estruturados facilita busca e correlacao.

3. Labels e cardinalidade no Loki
- Labels devem ser estaveis.
- Evite labels de alta cardinalidade (request_id, user_id, timestamp).
- Alta cardinalidade piora custo e performance.

4. Confiabilidade
- Use buffer e arquivos de estado (`DB`) para evitar perda.
- Ajuste `Mem_Buf_Limit`, retries e politicas de flush.

5. Observabilidade do proprio Fluent Bit
- Habilite endpoint HTTP de metrics.
- Monitore taxa de ingestao, retries, dropped records e backpressure.

6. Operacao e troubleshooting
- Validar parse de logs com amostras reais.
- Checar conectividade Fluent Bit -> Loki.
- Verificar filtros que descartam logs demais.
- Revisar consumo de CPU/memoria e tuning de flush/buffer.

## Comandos uteis de troubleshooting

Logs do Fluent Bit:

```bash
docker compose logs -f fluent-bit
```

Logs dos servicos:

```bash
docker compose logs -f service-a
docker compose logs -f service-b
```

Teste de disponibilidade do Loki:

```bash
curl -s http://localhost:13100/ready
```

## Encerrar ambiente

```bash
docker compose down
```

Para remover volumes (apaga dados Loki/Grafana):

```bash
docker compose down -v
```