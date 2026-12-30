---
paths:
  - "src/test/**"
---

# Testing

## Which kind of test

| Testing | Use |
|---|---|
| Endpoints, bulk loads, or anything saved to the database | Integration test, `IT_<number>_<Name>ITCase.java` |
| Helpers, JSON output, or validator logic that needs no database | Unit test, `<Class>Test.java`, with Mockito where needed |

Don't mock the database to test persistence. Cover it with an integration test through the API.

Test the database where data goes in: the bulk load, create and update endpoints. Don't write integration tests that build a dataset to check output, such as the `/document/` endpoints the indexers read. Cover how a document is built with a unit test of its service or builder.

## Running tests

- `make test` runs the unit tests.
- `make integration-test` builds the application and runs the integration tests. It needs Docker, because it starts PostgreSQL and OpenSearch in containers, and it is slow.
- Report failures with their cause. Never change an assertion, loosen a count or remove a test just to make it pass.

## Integration tests

- Extend `BaseITCase`, and copy the class annotations from a similar test.
- Every integration test has its own number. Never reuse one, and check both `origin/alpha` and open pull requests before picking it.
- Use the same number in the file name, `@Order` and `@DisplayName`. Pick one in the range of similar tests, for example `01xx` for entity bulk loads and `03xx` for entity endpoints.
- All integration tests share one database and run in `@Order` sequence, and some use data created by earlier ones. A test can fail when run alone, and changing existing test data can break later tests.
- Use identifiers that no other test uses, such as `GENETEST:Gene0001`.
- Create supporting data with the `create...` and `get...` helpers in `BaseITCase`. Check for an existing helper before writing one.
- Query with `/find` (`findByParams`), never `/search` (`searchByParams`). Don't add tests that make a search fail on purpose.
- Don't rely on the order of a returned list unless the API guarantees it. Use `containsInAnyOrder` or `find { ... }` instead of `[0]`, unless the list can only have one item.

## Bulk load tests

Every new load, and every new validation rule, needs fixture files covering each condition. They go in the load's folder under `src/test/resources/bulk/`, with one condition per file, named `<prefix>_<number>_<description>.json`:

| Prefix | Covers |
|---|---|
| `AF` | All fields filled in |
| `MR` | A required field is missing |
| `ER` | A required field is empty |
| `IV` | A field has an invalid value |
| `MN` | Non-required fields are missing |
| `EN` | Non-required fields are empty |
| `UD`, `UM`, `UE` | Updating a record: changed fields, missing fields, empty fields |
| `MD`, `ED` | One of several fields that depend on each other is missing or empty, such as a relation without its reference. Include the case where all of them are, which is valid |
| `MM` | Two fields are valid alone but don't match each other |
| `US` | A valid value that the load doesn't support |
| `NS` | A field the load doesn't store yet, so the record loads with a warning |
| `UR` | The record refers to something that isn't in the database, and is skipped |
| `KI` | A known issue, skipped on purpose |
| `VT`, `VS` | A taxon or subject that is valid for one data provider. Load it as that provider, and as another one to check that it fails |
| `DN`, `DX`, `DR`, `DE` | Duplicates in the file: notes, cross references, relations or references, whole entries |
| `SI`, `NT`, `XR` | Handling of secondary ids, notes, or cross references |
| `DL` | A record that the test deletes |
| `AS`, `IF` | Phenotype annotations only: adding a secondary annotation to a primary one, and inferring a primary one |
| `GFF` | GFF loads only: one file for each feature type |

- Use the first prefix that fits. If none does, tell the user which one you suggest, because adding it to this table needs its own pull request.
- Copy the formatting and structure of the existing fixtures in that folder, or of a similar load if the folder is new.
- Check results with `checkSuccessfulBulkLoad`, `checkFailedBulkLoad`, `checkSkippedBulkLoad`, `checkWarningBulkLoad` or `checkBulkLoadRecordCounts`.
- After a successful load, read the record back through the API and check its fields. Don't stop at the record counts.
