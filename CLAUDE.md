# AGR Curation

## Overview

Curation API, bulk load system and curation UI for the Alliance of Genome Resources (AGR). This system is the source of truth for AGR data: Model Organism Databases (MODs) submit data here, curators edit it in the UI, and downstream systems read it through the REST API.

Environments are `alpha` (development), `beta` (testing) and `production`. See "Releasing and deploying" in `README.md`.

## Tech Stack

- **API:** Java, Quarkus, Maven, RESTEasy, Hibernate ORM, Flyway, Quartz, Lombok
- **Data stores:** PostgreSQL (primary), OpenSearch (search, through Hibernate Search), S3 (load files)
- **UI** (`src/main/cliapp`): React, Vite, PrimeReact, TanStack Query, react-router-dom, Vitest
- **Auth:** AWS Cognito
- **Ontologies:** OWL API with the ELK reasoner

Versions are in `pom.xml` and `src/main/cliapp/package.json`.

## Project Layout

Java code is in `src/main/java/org/alliancegenome/curation_api/`:

| Path | Contents |
|---|---|
| `interfaces/` | REST endpoint definitions: paths, parameters and JSON views |
| `controllers/` | Implementations of those interfaces, which call services |
| `services/` | Business logic and transactions, with validators in `services/validation/` |
| `dao/` | Database and search queries |
| `model/entities/` | Database entities |
| `model/ingest/dto/` | Objects that submitted files are read into |
| `jobs/` | Bulk load scheduling, processors and executors |

Endpoints are defined in the `*Interface` classes, controllers implement them and call services, and services use a DAO directly or through a helper, such as a validator. Details are in `.claude/rules/java/general.md`.

UI code is in `src/main/cliapp/src/`:

| Path | Contents |
|---|---|
| `routes.jsx` | The URL of every page |
| `containers/` | Mostly one folder per page, such as `allelesPage/` with the allele table, detail and create pages, form and reducer |
| `components/GenericDataTable/` | The table behind every main entity table |
| `components/Editors/` | Widgets, form and table fields, and ready-made editors and autocompletes, described in its `README.md` |
| `components/` | Other shared components, such as cell templates in `Templates/` |
| `hooks/` | Shared hooks, including those for detail pages and lists saved through their own endpoint |
| `service/` | API calls: a service class for each entity, and hooks that wrap them with TanStack Query |
| `constants/` | Endpoint names, filter and sort fields |
| `utils/` | Shared helpers |
| `tools/jest/` | Test setup and helpers |

Pages are built from the shared components and call the API through `service/`. Details are in `.claude/rules/ui/general.md`.

Elsewhere:

| Path | Contents |
|---|---|
| `src/main/cliapp/` | Curation UI |
| `src/main/resources/db/migration/` | Flyway migrations |
| `src/main/resources/application.properties.defaults` | Default configuration. Add new settings here, because `application.properties` is a local copy that isn't committed |
| `src/test/` | Java tests and their fixture files |

## Rules

The rules for writing code are in `.claude/rules/`. Each file has a `paths:` header and is only loaded automatically when a matching file is opened with the Read tool, so creating a new file, editing from search output or viewing a file through the shell doesn't load it.

**Before writing or editing a file, including a new one, read every rule file whose `paths:` match it, unless it is already loaded in this session.** Tell any agent you spawn to do the same.

| Changing | Read first |
|---|---|
| Any Java file | `java/general.md` and `java/style.md` |
| Interfaces, controllers, services or DAOs | `java/base-classes.md` |
| Validators | `java/validators.md` and `java/base-classes.md` |
| Entities | `java/entities.md` and `ui/filter-fields.md` |
| DTOs | `java/dtos.md` and `java/bulk-loads.md` |
| Bulk load jobs, load services and bulk load entities | `java/bulk-loads.md` |
| Anything in `src/test/` | `java/testing.md` |
| Flyway migrations | `database/migrations.md` |
| Any UI file | `ui/general.md` and `ui/style.md` |
| UI tables, detail pages, forms, editors or filters | The matching files in `ui/` |
| UI tests and mocks | `ui/testing.md` |
| Dockerfiles and compose files | `docker.md` |

The `paths:` headers are the source of truth if this table and they disagree.

## Build, Run and Test

| Command | Does |
|---|---|
| `make apirun` | Runs the API in dev mode on port 8080 |
| `make uirun` | Runs the UI on port 3000, using the local API |
| `make uirunalpha` | Runs the UI using the alpha API, so edits change real alpha data |
| `make test` | Java unit tests |
| `make integration-test` | Java integration tests (needs Docker) |
| `make uitest` | UI tests |
| `make checkstyle` | Java style check |
| `make prettier-check` | UI formatting check |

Local setup, including PostgreSQL and OpenSearch, is described in `README.md`.

## Architecture

```
MOD submissions ──┐
FMS files ────────┼──► bulk loads ──► PostgreSQL ──► OpenSearch
External URLs ────┘                       ▲               │
                                          │               │
                     curation UI ◄──► REST API (/api) ◄───┘
                                          │
                                          ▼
                              agr_java_software indexers ──► public website
```

- **REST API:** served under `/api`. The OpenAPI definition is at `/openapi`. Request formats for the `/search` and `/find` endpoints are in `SEARCH.md` and `FIND.md`.
- **Bulk loads:** the main way data gets in. Details are in `.claude/rules/java/bulk-loads.md`.
- **Data model:** entities follow the LinkML schema in the `agr_curation_schema` repo. `@AGRCurationSchemaVersion` records the schema versions each class supports. `AuditedObject` is the base class that tracks who changed a record and when.
- **Search:** annotated entities are indexed into OpenSearch by Hibernate Search, and the MassIndexer rebuilds indexes from PostgreSQL. These clusters are separate from the Elasticsearch clusters behind the public website.

### Related repositories

| Repository | Relationship |
|---|---|
| `agr_curation_schema` | LinkML schema that defines the data model |
| `agr_chipmunk` | File Management System (FMS), the source of FMS loads |
| `agr_mati` | Identifier service, called from `MatiService` |
| `agr_java_software` | Reads this API to build the public website's indexes, and depends on this repo's `agr_curation_api` Maven artifact, so changes to API interfaces or model classes can break it |

## Workflow

- Don't commit, push, create branches or open pull requests unless the user asks.
- Branch from `alpha` and name the branch after the ticket only, such as `SCRUM-1234`. Pull requests go back into `alpha`. Fixes for beta and production use release branches, described under "Branching" in `README.md`.
- Start commit messages and pull request titles with the ticket number, such as `SCRUM-1234 Fix allele search`.
- Keep each change to what the ticket asks for. Don't mix in unrelated fixes, refactoring or dependency upgrades.
- Never commit passwords, tokens, personal email addresses, build output, IDE files or other generated files. This repository is public.
- Don't leave debug or temporary changes behind, such as a disabled load, a lower memory setting or a SNAPSHOT version.
- **Before creating a pull request on GitHub, check the whole change against these rules with the `agr-code-review` skill.** Do it every time, even if the rules were already loaded while writing the code. Fix what it finds, and ask the user about anything you would leave as it is, before opening the pull request.
- In the pull request description, link the ticket, say what changed, and give a test plan that was actually run.
- Before calling work finished, run the tests and style checks for the code you changed, and report anything that failed or wasn't run.
- Merging into `alpha` deploys it. Pull requests that don't need a deployment, such as documentation changes, get the `no-deploy` label.
- Say what has to happen after a deployment, such as a reindex or rerunning a load.
