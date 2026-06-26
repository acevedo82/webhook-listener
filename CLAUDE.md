# Webhook Listener — Claude Context

## What this is
Spring Boot 3.3.5 / Java 17 HTTP+HTTPS webhook sink. Receives POST `/webhook`,
stores to in-memory H2, and shows a Thymeleaf UI at `/`.

## Build & run

```bash
mvn test                  # runs 2 MockMvc tests, no server needed
mvn spring-boot:run       # starts HTTP :8080 + HTTPS :8443
```

The keystore (`src/main/resources/keystore.p12`) is already committed. If you
need to regenerate it:
```bash
keytool -genkeypair -alias webhook -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore src/main/resources/keystore.p12 \
  -storepass changeit -validity 3650 \
  -dname "CN=localhost, OU=dev, O=dev, L=dev, ST=dev, C=US"
```

## Key constraints (do not relax without asking)
- **No JPA, no Lombok** — plain JdbcTemplate + vanilla Java records/maps.
- **No JS frameworks** — Thymeleaf server-render only. List page uses native
  `<meta http-equiv="refresh">`.
- **Always HTTP 200** from `/webhook`, regardless of payload.
- H2 is **in-memory** — data is lost on restart by design.

## Source layout

```
src/main/java/com/example/webhook/
  WebhookListenerApplication.java   # @SpringBootApplication entry
  WebhookController.java            # all request handling + housekeeping
  HttpConnectorConfig.java          # adds plain HTTP connector on :8080

src/main/resources/
  application.properties            # ports, SSL, tunable knobs
  schema.sql                        # auto-run on startup by Spring
  templates/list.html               # request list + auto-refresh
  templates/detail.html             # single request detail
```

## Tunable properties (`application.properties`)

| Property | Default | Effect |
|---|---|---|
| `server.port` | `8443` | HTTPS port |
| `http.port` | `8080` | Plain HTTP port |
| `ui.refresh-seconds` | `5` | List page auto-refresh; `0` disables |
| `housekeeping.keep` | `200` | Max rows retained; trimmed on each insert |

## Database

Single table `webhook_request` (H2 in-memory):

```sql
id          BIGINT AUTO_INCREMENT PRIMARY KEY
received_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
remote_addr VARCHAR(64)
query       VARCHAR(2048)
headers     CLOB   -- "name: value\n" per line
body        CLOB
```

Housekeeping runs on every insert — one `DELETE … WHERE id NOT IN (SELECT TOP N …)`.
No scheduler. Marked `// ponytail:` in `WebhookController.java`.

## Testing

```bash
# Unit/integration
mvn test

# Manual smoke test (app must be running)
curl -i  -X POST http://localhost:8080/webhook  -d '{"hello":"world"}'
curl -ik -X POST https://localhost:8443/webhook -H 'X-Test: 1' -d 'payload'
# then open http://localhost:8080/
```

Tests use `WebEnvironment.MOCK` + `server.ssl.enabled=false` — no keystore
needed to run them.

## Known shortcuts (ponytail decisions)
- Headers stored as plain text blob, not individual columns — add columns only
  if you need to filter/search by header value.
- No auth — intended as a local/trusted-network tool.
- No pagination — capped at `housekeeping.keep` rows.
- In-memory only — switch `spring.datasource.url` to `jdbc:h2:./data` for
  file-based persistence.
