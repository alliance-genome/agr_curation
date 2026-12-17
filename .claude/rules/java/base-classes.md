---
paths:
  - "src/main/java/org/alliancegenome/curation_api/interfaces/**/*.java"
  - "src/main/java/org/alliancegenome/curation_api/controllers/**/*.java"
  - "src/main/java/org/alliancegenome/curation_api/services/**/*.java"
  - "src/main/java/org/alliancegenome/curation_api/dao/**/*.java"
---

# Base Interfaces, Controllers, Services and DAOs

Each layer has base classes that already provide create, read, update, delete, find, search and reindex. A new entity normally needs four small classes, plus overrides for what is really different. `Species` is a complete simple example, and `Antibody` is one for an entity that is also bulk loaded.

## Which base to extend

| Entity | Interface | Controller | Service |
|---|---|---|---|
| Looked up by database id | `BaseIdCrudInterface` | `BaseEntityCrudController` | `BaseEntityCrudService` |
| `SubmittedObject`, looked up by curie or MOD identifier | `BaseSubmittedObjectCrudInterface` | `SubmittedObjectCrudController` | `SubmittedObjectCrudService` |
| Ontology term | `BaseOntologyTermCrudInterface` | `BaseOntologyTermController` | `BaseOntologyTermService` |
| Annotation | `BaseIdCrudInterface` | `BaseEntityCrudController`, or `BaseAnnotationDTOCrudController` if it is loaded from a DTO | `BaseAnnotationCrudService`, or `BaseAnnotationDTOCrudService` if it is loaded from a DTO |
| Association loaded from a DTO | `BaseIdCrudInterface` | `BaseEntityCrudController` | `BaseAssociationDTOCrudService` |

| DAO | Use for |
|---|---|
| `BaseSQLDAO` | Database entities |
| `BaseCurieSQLDAO` | Database entities that are given an AGRKB curie. Adds finding and filling in missing curies |
| `BaseESDAO` | The external literature search index only. Curation's own search goes through `BaseSQLDAO` |

## Interfaces

- The base interfaces define the standard endpoints: `POST /`, `POST /multiple`, `PUT /`, `GET` and `DELETE` by id, curie or identifier, `POST /find`, `POST /findForPublic`, `POST /search` and `GET /reindex`.
- `POST /multiple` may skip validation that the single create and update do. If a call fails, the caller has to fix it.
- Add `BaseUpsertControllerInterface` for `POST /upsert` with a DTO.
- To return a different JSON view, override the method in the entity's interface and repeat its HTTP method, `@Path` and `@JsonView`. Don't change the base interface, because that affects every entity.
- Give every endpoint method its own `@JsonView`, even when they are all the same, so it's clear what each one returns.

## Controllers

- Always use `@RequestScoped`. Inject the service, and pass it to the base class in an `init()` method marked `@PostConstruct`: `setService(speciesService)`. Ontology controllers also pass the term class.
- Don't override a method just to call the same service method. The base class already does that.

## Services

- Use `@RequestScoped`, unless the service holds data shared across requests (see `general.md`). Inject the DAO, and pass it to the base class in `init()`: `setSQLDao(speciesDAO)`.
- **The base `create` and `update` don't validate anything.** They save whatever they are given. If users can edit the entity, override both, mark them `@Transactional`, and call the entity's validator before saving.
- Loaded entities implement `upsert(dto, dataProvider)`, which comes from `BaseUpsertServiceInterface`. `runLoad` in `LoadFileExecutor` calls it for each record.
- `deprecateOrDelete` sets the record to obsolete when `deprecate` is `true`, and deletes it otherwise. Override it when the entity is used by other records, to decide what happens to them.
- `SubmittedObjectCrudService.findByIdentifierString` searches by curie if the value starts with `AGRKB:`, and by `primaryExternalId` and `modInternalId` otherwise.

## DAOs

- Always use `@ApplicationScoped`, with a constructor that passes the entity class: `super(Species.class)`. Most DAOs need nothing else.
- **Use `findByParams` or `searchByParams` instead of writing a query.** Add a DAO method with its own query only when they can't do the job, for example for large batch reads.
- `find...` methods query PostgreSQL. `search...` methods query OpenSearch and then load the results from PostgreSQL, so they only work for `@Indexed` entities and only show what has been indexed.

| Need | Method |
|---|---|
| One record by id | `find(id)` |
| Records by one field | `findByField(field, value)` |
| Records matching any of several fields | `findByFields(fields, value)` |
| Records by several conditions | `findByParams(params)` |
| Only ids | `findIdsByParams(params)`, with an empty map for all ids |

- Field names can follow relationships: `dataProvider.abbreviation`. Use the constants in `EntityFieldConstants` where there is one. Conditions are combined with AND, unless `params` has `query_operator` set to `or`.

### Behavior to watch for

- `findByField`, `findByFields` and `findIdsByFields` return `null` when nothing matches. `findByParams` and `findIdsByParams` return an empty result instead.
- A `null` value in `params` means "this collection is empty", not "this column is null".
- `params` values can be a `String`, `Integer`, `Long`, `Boolean`, enum, `List` or `Set`. **Any other type is ignored and only logged**, so the query returns more records than it should.
- `findByParams` removes `query_operator` and `debug` from the map it is given, so build a new map for each call.
- `findByParams` sets `totalResults` only when both page and limit are 0, and then it returns only the count.
- `findAllIds()` loads every full record to get its id. Use `findIdsByParams` instead.
- `merge(entity)` returns the object it was given, not the managed copy, so later changes to that object aren't saved.
- `remove(id)` turns a database constraint error into an `ApiErrorException` that names the constraint.
- `removeByIds` deletes one record at a time on purpose, so that cascades and orphan removal work. Don't replace it with a bulk `DELETE`.
- `persist`, `merge`, `remove` and `removeByIds` have their own `@Transactional`. Leave it there, because executors use it to save the status of a load. It joins the service's transaction when there is one.
