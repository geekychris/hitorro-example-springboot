<p align="center">
  <img src="assets/logo.png" alt="Hitorro Example Springboot logo" width="180">
</p>

# HiTorro runtime (hitorro-example-springboot)

The Spring Boot application that runs HiTorro: it hosts the **DMS REST API v1**, the document, search, KV-store, type-system
(JVS) and NLP/retrieval/feature services, and a React UI for exercising them. It runs on mp2 (NodePort 31820).
It also absorbs the former `hitorro-jvs-example-springboot` playground; see [docs/jvs-playground.md](docs/jvs-playground.md).

## What is in it

- **DMS REST API** at `/api/v1/**` (`hitorro-dms-api`): objects, versions, content, ACLs, check-out/in, audit.
- **Document management** example endpoints, filesystem crawler, KV store (RocksDB), Lucene search, embeddings.
- **JSON type system (JVS)** with NLP enrichment, retrieval, features, NDJSON pipelines, unit/time, wire transport.
- **React UI** (`react-app/`, built into `src/main/resources/static`), Swagger UI, structured logging.

## Run it

Prerequisites: Java 21, Maven 3.8+, Node 18+ (UI development only), a `hitorro-all` checkout for `HT_BIN`.

```bash
# Local development (loopback only, dev tools on, still behind credentials): see "Security" below
HT_BIN=~/code/hitorro-all ./run-local.sh --build

# Plain run with the default (locked-down) profile
export APP_PASSWORD=<choose-one>        # otherwise Spring Boot prints a generated password at startup
mvn -B -s settings.xml spring-boot:run
```

UI: http://localhost:8080 (browser asks for the basic-auth user/password). Swagger: `/swagger-ui.html`.

### Docker

```bash
cd docker_build
cp .env.example .env            # .env is git-ignored; set real values in it
docker compose up               # H2: needs SPRING_DATASOURCE_PASSWORD
docker compose -f docker-compose-postgres.yml up   # PostgreSQL: needs POSTGRES_PASSWORD
```

No compose file holds a password: they read `SPRING_DATASOURCE_PASSWORD` / `POSTGRES_PASSWORD` from the environment
or `docker_build/.env` and refuse to start (`${POSTGRES_PASSWORD:?set POSTGRES_PASSWORD}`) when it is missing. See
[docs/docker.md](docs/docker.md).

### PostgreSQL

Point `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` at a PostgreSQL database; the dialect is detected from the URL.
`application.yml` must keep `globally_quoted_identifiers: false` and `PhysicalNamingStrategyStandardImpl`: basedms runs a
second SessionFactory with unquoted SQL, and quoted names (`"commitCount"`) make it fail on PostgreSQL with
`column "commitcount" ... does not exist`. `PostgresRuntimeTest` boots the app on PostgreSQL and creates and lists a DMS
object through `/api/v1`.

### Tests

```bash
mvn -B -s settings.xml -Dmaven.repo.local=$PWD/.mvn-repo-iso verify
```

`PostgresRuntimeTest` (Testcontainers) needs a Docker daemon and is skipped without one.

## Security (default profile)

| Surface | Default | `local` profile (127.0.0.1 only) |
|---|---|---|
| DMS API `/api/v1/**` | own auth: `hdms_` API token or OIDC JWT, 401 without | same |
| UI, `/api/**`, Swagger | HTTP basic (`APP_USER` / `APP_PASSWORD`) | same (no built-in password: unset, Spring Boot logs a generated one) |
| Actuator | `health` only, no details, no auth | adds info, metrics, hitorro (auth) |
| H2 console | off | on, behind basic auth |
| telnet/SSH shell (5050/5022) | off | off (no bind-address setting in the CLI library) |
| Crawler, filesystem and git-tools endpoints | not registered (404) | on (`hitorro.local-tools.enabled`) |

Credentials come from the environment, never from `application.yml`; see [docs/CONFIGURATION.md](docs/CONFIGURATION.md).

## DMS REST API, run locally

The app hosts the DMS REST API v1 at `/api/v1/**` (module `hitorro-dms-api` from hitorro-spring-boot, on
`hitorro-basedms` 4.9.0). It covers objects (documents and folders), versions, content, ACLs, version labels,
check-out/check-in and the audit trail, (since hitorro-spring-boot 4.3.0) virtual documents, assemblies,
diff/render and lifecycles, and (since 4.5.0) rendition management (list, attach, delete, transform), the
transformations a format or file allows, the assemblies of a document, reordering or rebinding children, and (since 4.6.0)
replacing a file's primary content in place without a new version (`PUT /api/v1/contents/{id}/primary`), and (since 4.8.0)
full-text and attribute search (`GET /api/v1/search`, admin re-index `POST /api/v1/admin/search/reindex`), and (since 4.9.0)
deleting a document, version or rendition also deletes its content files, with an admin orphan-file sweep
(`POST /api/v1/admin/files/orphan-sweep`, dry run unless `delete=true`). It has its own
security: `hdms_` API tokens as bearer tokens, plus OIDC JWTs when `hitorro.dms.api.oidc.issuer-uri` and `audience` are set
(since 4.7.0: single sign-on, first-sign-in provisioning and `POST /api/v1/session`; see the hitorro-spring-boot README).

```bash
TOKEN=$(cat ~/.hitorro/dms-local-token)                # written by the local profile on first start, mode 600
API=http://localhost:8080/api/v1
curl -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"type":"folder","title":"Projects"}' $API/objects
curl -H "Authorization: Bearer $TOKEN" "$API/objects?q=Projects"
curl -i $API/objects                                   # 401: no token
```

The `local` profile (`DmsLocalBootstrap`) creates a DMS admin user, a file store in `./data/files` and the token. Delete
the token file to be issued a new one. The H2 database is `./data/hitorrodb`; delete `./data` to start again. The OpenAPI description
is at `/api-docs/dms-v1` (YAML: `/api-docs.yaml/dms-v1`; public, no token needed, since hitorro-spring-boot 4.4.0).

## Documentation

| Topic | Page |
|---|---|
| Architecture, runtime role, security model | [docs/architecture.md](docs/architecture.md) |
| Configuration and environment variables | [docs/CONFIGURATION.md](docs/CONFIGURATION.md) |
| DMS, extending entities | [docs/dms.md](docs/dms.md) |
| Search (Lucene), semantic search, embeddings | [docs/search.md](docs/search.md), [docs/semantic-search.md](docs/semantic-search.md), [docs/embeddings.md](docs/embeddings.md) |
| KV store | [docs/kvstore.md](docs/kvstore.md) |
| Type system, MLS | [docs/type-groups-indexing.md](docs/type-groups-indexing.md), [docs/field-configuration.md](docs/field-configuration.md), [docs/mls-translation.md](docs/mls-translation.md) |
| JVS playground features (NLP, retrieval, features, pipelines) | [docs/jvs-playground.md](docs/jvs-playground.md) |
| Docker | [docs/docker.md](docs/docker.md), [docs/docker-troubleshooting.md](docs/docker-troubleshooting.md) |
| UI | [docs/ui.md](docs/ui.md), [docs/react-app.md](docs/react-app.md) |
| Structured logging | [docs/structured-logging.md](docs/structured-logging.md) |
| Troubleshooting | [docs/troubleshooting.md](docs/troubleshooting.md) |
| Guides (IntelliJ, S3, tests, ...) | [docs/guides/](docs/guides/) |

Agent/contributor guidance: [AGENTS.md](AGENTS.md).
