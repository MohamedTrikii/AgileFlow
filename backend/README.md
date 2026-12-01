# AgileFlow — backend

Spring Boot 3.5 · Java 21 · PostgreSQL 16 · Flyway · springdoc-openapi · Actuator.

## Packages
```
com.agileflow
├── common/            # cross-cutting: config (CORS, OpenAPI), error handling (ApiError, exceptions)
└── <feature>/         # one package per feature, e.g. project/
    ├── api/           # REST controller + request/response DTOs
    ├── application/   # service: use cases, business rules, mapping
    ├── domain/        # entities and enums
    └── infrastructure/# Spring Data repositories
```

## Run locally (without Docker)
Needs a PostgreSQL on `localhost:5432` (database/user/password `agileflow`, or set the variables below).
```bash
./mvnw spring-boot:run
```
| Variable | Default |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/agileflow` |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | `agileflow` / `agileflow` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` (comma-separated) |
| `SERVER_PORT` | `8080` — use `8081` when the gateway runs locally too |

## Test
```bash
./mvnw verify   # unit + integration tests; integration tests start PostgreSQL with Testcontainers (Docker required)
```

## URLs
With Docker the backend has no published port: use the gateway on http://localhost:8080 (see [gateway/README.md](../gateway/README.md)). Run alone:
- Health: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html · OpenAPI: http://localhost:8080/v3/api-docs
