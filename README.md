# webhook-listener

A lightweight HTTP/HTTPS webhook sink. Receives any POST, stores it in an
in-memory database, and lets you browse captured requests in a dark-mode web UI.

Useful for local development, debugging, and testing systems that fire webhooks.

## Features

- Accepts `POST /webhook` on both plain HTTP and HTTPS simultaneously
- Stores method, remote IP, query string, all headers, and raw body
- Browse requests at `http://localhost:8080/` — list auto-refreshes every 5 s
- Keeps the last 200 requests; older ones are trimmed automatically
- Self-signed certificate included (regenerate with one `keytool` command)
- Zero persistence — data lives in memory and disappears on restart

## Stack

- Java 17
- Spring Boot 3.3.5 (web, thymeleaf, jdbc)
- H2 in-memory database
- Vanilla HTML/CSS via Thymeleaf — no JS framework

## Quick start

```bash
mvn spring-boot:run
```

That's it. The keystore is already in the repo.

| Endpoint | URL |
|---|---|
| Webhook receiver | `http://localhost:8080/webhook` |
| Webhook receiver (TLS) | `https://localhost:8443/webhook` |
| Request browser | `http://localhost:8080/` |

## Sending test webhooks

```bash
# HTTP
curl -i -X POST http://localhost:8080/webhook \
  -H 'Content-Type: application/json' \
  -d '{"event":"test","payload":42}'

# HTTPS (self-signed, use -k to skip cert verification)
curl -ik -X POST https://localhost:8443/webhook \
  -H 'X-Source: my-service' \
  -d 'plain text body'
```

Both return `HTTP 200` with an empty body regardless of payload.

## Configuration

Edit `src/main/resources/application.properties`:

```properties
http.port=8080             # plain HTTP port
server.port=8443           # HTTPS port
ui.refresh-seconds=5       # list page refresh interval (0 = disable)
housekeeping.keep=200      # max requests retained in memory
```

## Regenerating the self-signed certificate

```bash
keytool -genkeypair -alias webhook -keyalg RSA -keysize 2048 \
  -storetype PKCS12 \
  -keystore src/main/resources/keystore.p12 \
  -storepass changeit -validity 3650 \
  -dname "CN=localhost, OU=dev, O=dev, L=dev, ST=dev, C=US"
```

## Running tests

```bash
mvn test
```

Tests use MockMvc and an in-memory context — no running server or keystore
needed.

## Notes

- **No auth** — intended for local or trusted-network use only.
- **In-memory only** — switch `spring.datasource.url` to `jdbc:h2:./data` in
  `application.properties` for file-based persistence across restarts.
- HTTPS uses a self-signed certificate. Real clients will need `-k` (curl) or
  cert trust configured. For production use, swap in a proper certificate.
