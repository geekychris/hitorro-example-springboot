# Architecture

hitorro-example-springboot is **the HiTorro runtime**: one Spring Boot 4.1.3 / Java 21 application, on HiTorro 4.x and
Jackson 3, that hosts the DMS REST API and the example/playground services. It is deployed to mp2 as NodePort 31820.

```
 browser ── React UI (static, same origin) ──┐
 clients ── /api/v1/**  (DMS API, own chain) ─┤──> Spring Boot ──> HiTorro service framework
 scripts ── /api/**     (basic auth)         ─┘        │            ├─ DMS (basedms, H2 / PostgreSQL / MySQL)
                                                      │            ├─ Lucene index, KV store (RocksDB)
                                                      │            └─ JVS type system, NLP, retrieval, features
```

## Packages (`com.hitorro.example`)

`config` (security, KV store, OpenAPI, local bootstrap), `controller` (REST), `service` (application services),
`search`, `logging`, `jvssql`, `playground`, `entities`, `commands`.

## Security model

- `AppSecurityConfig` is a default-deny chain: only `/actuator/health` and the static UI shell are public; all else needs
  HTTP basic. There is no catch-all `permitAll()`.
- hitorro-dms-api registers its own, earlier-ordered chain for `/api/v1/**` (API tokens / OIDC). Anonymous calls get 401.
- Dangerous surfaces (H2 console, telnet shell, DMS crawler, filesystem example, git tools) exist only under the `local`
  profile, which binds to 127.0.0.1. `DefaultProfileSecuritySmokeTest` and `LocalProfileSecurityTest` prove both states.
- Configuration and secrets: [CONFIGURATION.md](CONFIGURATION.md).

## Endpoint map (additions from the JVS playground)

See [jvs-playground.md](jvs-playground.md) for `/api/nlp`, `/api/retrieval`, `/api/features`, `/api/unittime`,
`/api/jvs/pipeline` and `/api/wire`.
