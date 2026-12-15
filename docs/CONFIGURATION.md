# Configuration

All secrets come from the environment. `application.yml` holds no credentials; the `local` profile
(`application-local.yml`, loopback only) turns the developer tools on but adds no credentials.

| Variable | Property | Default (base) | Default (`local`) |
|---|---|---|---|
| `APP_USER` | `spring.security.user.name` | `app` | same |
| `APP_PASSWORD` | `spring.security.user.password` | unset: Spring Boot generates one and logs it at startup | same |
| `SPRING_DATASOURCE_URL` | `spring.datasource.url` | file H2 `./data/hitorrodb` | same |
| `SPRING_DATASOURCE_USERNAME` | `spring.datasource.username` | `sa` | `sa` |
| `SPRING_DATASOURCE_PASSWORD` | `spring.datasource.password` | empty | same (an existing `./data/hitorrodb` needs the password it was created with) |
| `HITORRO_S3_ACCESS_KEY` / `HITORRO_S3_SECRET_KEY` | `hitorro.filesystem.s3.*` | empty (S3 filesystem is disabled anyway) | same |
| `HT_BIN` / `HT_HOME` | `hitorro.ht-bin` / `hitorro.ht-home` | `~/hitorro`, `~/hthome` | same |
| `SPRING_AI_OLLAMA_CHAT_OPTIONS_MODEL` | Ollama chat model | `llama3.2` | same |
| `HITORRO_CLI_ENABLED` | docker profile: native CLI | `false` | n/a |
| `POSTGRES_PASSWORD` | `docker_build/docker-compose-postgres.yml`: the postgres container and the app's datasource | none: compose refuses to start without it | n/a |

## Profiles and feature switches

| Switch | Default | Turned on by |
|---|---|---|
| `local` profile | off | `./run-local.sh`, `SPRING_PROFILES_ACTIVE=local` (never on a shared host) |
| `spring.h2.console.enabled` | `false` | `local` |
| `hitorro.local-tools.enabled` (crawler, filesystem example, git tools) | `false` | `local` |
| `hitorro.cli.native-enabled` (telnet 5050 / SSH 5022) | `false` | explicitly, and only behind a loopback-only firewall rule: the CLI library has no bind-address property, so `local` leaves it off too |
| `management.endpoints.web.exposure.include` | `health` | `local` adds `info,metrics,hitorro` |

## Upgrading an existing deployment

The file H2 database in `./data/hitorrodb` was created with the old built-in password. Set
`SPRING_DATASOURCE_USERNAME=sa` and `SPRING_DATASOURCE_PASSWORD=<that password>` in the deployment (mp2, NodePort 31820)
before rolling out, plus `HITORRO_S3_*` if MinIO is used. Anything scraping `/actuator/metrics` or `/actuator/hitorro`
must be changed: only `/actuator/health` is exposed. The `dev` profile is now `local`.

## DMS API authentication

`/api/v1/**` is secured by hitorro-dms-api: `hdms_` API tokens as bearer tokens, plus OIDC JWTs when
`spring.security.oauth2.resourceserver.jwt.*` is set. It is independent of `APP_USER`/`APP_PASSWORD`.
