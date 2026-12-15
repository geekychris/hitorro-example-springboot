# JVS playground features

These came from `hitorro-jvs-example-springboot` (HITORRO-82). That repo is now superseded by this runtime; new work
happens here. Everything below sits behind the default authenticated chain (HTTP basic) and has its own React page.

| UI page | Endpoints | Source class |
|---|---|---|
| NLP | `POST /api/nlp/enrich`, `GET /api/nlp/status` | `NlpController` → `JvsService.enrichDocument` |
| Retrieval | `/api/retrieval/**` (indexes, datasets, execute, viewer, analyzer) | `RetrievalController` |
| Features | `/api/features/{status,extract,extract-batch,index,query,extracted,clear}` | `FeatureController` |
| NDJSON pipelines | `/api/jvs/pipeline/**` | `NdjsonPipelineController`, `NdjsonPipelineService` |
| Unit time | `/api/unittime/{status,categories,run}` | `UnitTimeController` |
| Wire transport | `/api/wire/{search,search/stream,documents/{key},health}` | `WireTransportController` |
| (API only) | `/api/jvs/{status,propaccess,documents,merge,validate,stem}`, `/api/jvs/search/**`, `/api/jvs/viewer/**`, `/api/jvs/project`, `/api/admin/engines` | `JvsToolsController`, `JvsSearchController`, `JvsViewerController`, `IndexProjectionController` |

## Differences from the old repo

- **Wire transport moved to `/api/wire/**`.** The old paths `/api/search`, `/api/documents/{key}` and `/api/health`
  collide with this app's own `SearchController`. hitorro-retrieval's remote providers build the root paths
  themselves, so the old "self-loop" demo (`POST /api/retrieval/transport/toggle`) answers 409 unless
  `hitorro.jvs-playground.self-loop-transport=true` and a peer serves the root paths.
- **No request chooses a filesystem path.** The demo dataset is the classpath resource `data/demo-documents.ndjson`,
  copied to `hitorro.jvs-playground.work-dir` (default: `${java.io.tmpdir}/hitorro-jvs-playground`); pipeline outputs
  are written next to that copy. `datasets/load` accepts only known dataset names.
- **JvsService no longer re-initialises HiTorro.** The runtime's starter owns HT_BIN/global properties.
- **Endpoints the example already had are kept as they were** (`/api/jvs/enrich`, `/types`, `/translate`,
  `/api/search`, `/api/luceneviewer`, `/api/gittools`). The old `/api/jvs/enrich` response shape
  (`original/enriched/typeName/tags`) is available at `/api/nlp/enrich`.
- The KV store for `DocumentStoreService` is `hitorro.jvs-playground.kvstore-path`
  (default `${HT_HOME}/data/jvs-playground-kvstore`) so it never contends for the RocksDB lock of `hitorro.kvstore.path`.

## Types and NLP data

The demo documents use the `demo_*` types. Install them into the runtime's type directory once:
`cp src/main/resources/config/types/demo/*.json $HT_BIN/config/types/`. The index also needs
`$HT_BIN/config/jsonconfigs/lucene_fields.json` (hitorro-all ships it). Tokens, entities and POS tags appear only when
`HT_BIN` carries the NLP data of a full hitorro-all checkout (OpenNLP/ONNX models arrive transitively through
hitorro-jsontypesystem); in a slim `HT_BIN` the enrichment endpoints answer with the document unchanged.

## Tests

`NlpControllerTest`, `RetrievalControllerTest`, `FeatureControllerTest`, `NdjsonPipelineControllerTest`,
`UnitTimeControllerTest`, `WireTransportControllerTest` run against the slim `src/test/resources/ht-bin`, which now
carries the demo types and `lucene_fields.json`.
