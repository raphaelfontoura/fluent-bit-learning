# Logs Estruturados com Tracing Distribuído

Este documento explica como você pode usar logs estruturados (JSON) com tracing distribuído (traceId, spanId, requestId) similares à configuração que você tinha no Loki4j.

## Estrutura implementada

### 1. Logback com JSON Encoder

Os serviços Spring Boot agora enviam logs estruturados em JSON:

```json
{
  "timestamp": "2026-05-15T11:49:37.663Z",
  "level": "INFO",
  "logger": "com.example.servicea.HeartbeatScheduler",
  "thread": "scheduling-1",
  "message": "Heartbeat OK. service-b respondeu: Ola do service-b",
  "application": "service-a",
  "ambiente": "docker",
  "host": "container-host",
  "mdc": {
    "X-Request-ID": "uuid-here",
    "traceId": "trace-uuid-here",
    "spanId": "span-uuid-here"
  }
}
```

### 2. Tracing Automático

Ambos os serviços agora:
- Capturam `X-Request-ID`, `traceId` e `spanId` dos headers HTTP (ou geram UUIDs se ausentes).
- Armazenam esses valores no MDC (Mapped Diagnostic Context) do Logback.
- Service-A forward esses headers ao chamar Service-B para manter correlação.

### 3. Fluent Bit enriquecimento

O Fluent Bit agora:
- Faz parsing do JSON estruturado no campo `log` via filtro `parser` (`logstash_json`).
- Mapeia `level` e `application` para labels do Loki (otimizado para evitar alta cardinalidade).
- Preserva todos os campos estruturados no payload do log, inclusive MDC com traceId/spanId/requestId.

## Como consultar logs com tracing

No Grafana Explore com Loki:

```logql
# Todos os logs de um serviço
{job="fluent-bit", app="service-a"}

# Logs de um nível específico
{job="fluent-bit", level="ERROR"}

# Logs com traceId específico (busca no conteúdo do log)
{job="fluent-bit"} | json | traceId="abc-123"

# Correlacionar logs entre serviços (mesmo traceId)
{job="fluent-bit"} | json | traceId="abc-123"
```

## Campos disponíveis em cada log

Todos estes campos estão disponíveis para query no Loki:

- `timestamp`: instante do log
- `level`: DEBUG, INFO, WARN, ERROR
- `logger`: classe que logou (ex: `com.example.servicea.ServiceBClient`)
- `thread`: thread que gerou o log
- `message`: mensagem do log
- `application`: nome da aplicação (service-a ou service-b)
- `ambiente`: ambiente (docker neste case)
- `host`: hostname do container
- `mdc.X-Request-ID`: identificador único da requisição HTTP
- `mdc.traceId`: identificador único da trace distribuída
- `mdc.spanId`: identificador único do span (operação)

## Fluxo de traceId em action

1. Cliente faz GET /api/proxy em service-a.
2. Interceptor `TracingInterceptor` no service-a gera/recupera traceId e armazena no MDC.
3. Service-A log: "Chamando endpoint do service-b" inclui traceId no MDC → JSON estruturado via logstash encoder → stdout.
4. Service-A faz request para service-b, interceptor `TracingClientInterceptor` adiciona headers (X-Request-ID, traceId, spanId).
5. Service-B recebe request, seu interceptor `TracingInterceptor` extrai headers e armazena no MDC.
6. Service-B log: "Requisição recebida em /api/message" inclui o mesmo traceId → stdout.
7. Fluent Bit captura ambos os logs, parse JSON, enriquece com container_id e level.
8. Loki recebe ambos com labels job=fluent-bit, level=INFO, app=service-a | app=service-b.
9. Uma única consulta `{job="fluent-bit"} | json | traceId="xxx"` retorna logs de ambos serviços correlacionados.

## Como testar

1. Subir stack: `docker compose up -d --build`.
2. Fazer request: `curl http://localhost:18080/api/proxy`.
3. Abrir Grafana em http://localhost:13000.
4. Ir a Explore, datasource Loki.
5. Consulta: `{job="fluent-bit"} | json | level="INFO"`.
6. Você verá logs estruturados com todos os campos JSON incluindo mdc.traceId.

## Comparação com sua config Loki4j original

Sua config original do logback:

```xml
<label>
    <pattern>job=integra-service,ambiente=${ambiente},application=${appName},instance=${HOSTNAME},level=%level</pattern>
</label>
<message>
    <pattern>
        {
        "level":"%level",
        "class":"%logger{36}",
        "thread":"%thread",
        "message": "%message",
        "requestId": "%X{X-Request-ID}",
        "traceId": "%X{traceId}",
        "spanId": "%X{spanId}"
        }
    </pattern>
</message>
```

Agora você tem:
- Labels no Loki: `job=fluent-bit,level=%level,app=%application` (Fluent Bit extrai do JSON).
- Message estruturada: JSON completo com todos os campos incluindo mdc (que contém X-Request-ID, traceId, spanId).

A diferença principal: você não envia logs direto de Java para Loki, mas sim via Docker (stdout) e depois Fluent Bit. Isso permite:
- Processar e enriquecer logs de qualquer container, não apenas Java.
- Centralizar política de parsing e labels.
- Reutilizar mesma infra para logs de múltiplas linguagens.
