---
paths:
  - "src/main/cliapp/src/constants/FilterFields.js"
  - "src/main/cliapp/src/containers/**"
  - "src/main/cliapp/src/components/Filters/**"
  - "src/main/cliapp/src/components/Editors/autocomplete/**"
  - "src/main/java/org/alliancegenome/curation_api/model/entities/**"
---

# Filter, Sort and Autocomplete Fields

**Every field name the UI sends to a `/search` endpoint must be a field in that endpoint's search index.** This covers `FIELD_SETS`, `FILTER_CONFIGS` and `AUTOCOMPLETE_CONFIGS` in `constants/FilterFields.js`, the sort field of every sortable column, and every `sortMapping`. A name that isn't indexed makes the whole search fail with an "Unknown field" error, so the table or autocomplete returns nothing.

Nothing checks this at build time. Check it by hand whenever you add or change one of these names, and whenever you rename a Java field or change its search annotations or a parent's `includePaths`.

## What each use needs

The backend code is `searchByParams` in `BaseSQLDAO`. `field` below is the name the UI sends.

| Use in the UI | Must be indexed |
|---|---|
| `input` filter: every field in the field set | `field` as text (`@FullTextField`) |
| `multiselect` or `dropdown` filter: the first field in the field set | `field` |
| Filter config or autocomplete with `useKeywordFields: true` | `field` and `field_keyword` |
| `aggregationFieldSet` | `field_keyword`, aggregable |
| Sortable column, and each field in a `sortMapping` list | `field_keyword`, sortable |
| `nonNullFields`, `nullFields`, `nonNullFieldsTable` | `field` |

- A column sorts by its `sortField`, then its `columnKey`, then its `field`. The UI sends that name and the backend adds `_keyword`.
- An `input` filter can't search a number, date or boolean field. Filter those through the `_keyword` field, or use a `dropdown` or `multiselect`.
- A keyword field is declared as `@KeywordField(name = "<field>_keyword", ...)`. Don't put `_keyword` in a name in `FilterFields.js` unless the config is meant to search the keyword field only.

## Checking a field path

Follow the path through the Java entities, starting from the entity the endpoint searches:

1. Each step before the last is a field with `@IndexedEmbedded`. Use the exact Java field name, including singular or plural: `crossReference` and `crossReferences` are different fields.
2. If that `@IndexedEmbedded` has `includePaths`, the rest of the path must be listed there, and `<path>_keyword` must be listed separately if it is needed. If it has `includeDepth`, the path must not go deeper than that.
3. The last step has `@FullTextField`, `@KeywordField` or `@GenericField` on the embedded class, or is declared by a bridge such as `BiologicalEntityTypeBridge`.

To confirm against a real index, compare with its mapping: `curl -s "$OS_ALPHA_URL/<index>-read/_mapping"`. The index is named after the entity class in lower case, such as `genediseaseannotation-read`. An environment's index only shows what has been deployed and reindexed there. The `opensearch` skill has more on querying these clusters.

`OS_LOCAL_URL`, `OS_ALPHA_URL`, `OS_BETA_URL` and `OS_PRODUCTION_URL` come from the developer's `.claude/settings.local.json` (see `.claude/settings.local.json.example`). If the variable is empty, ask the user to set it up, and never write a real hostname into a committed file. Only read from these clusters: `GET` requests and `POST` to `_search` or `_count`.

## Endpoints that search several indexes

- `disease-annotation`, `phenotype-annotation`, `biologicalentity` and the grouped ontology endpoints, such as `anatomicalterm`, search the indexes of all their subclasses. A field has to be in at least one of them.
- A field set shared by several tables or autocompletes must be valid for every endpoint that uses it. Per-type paths, such as `geneSymbol.formatText`, exist only on that type's index. Send them only to that type's endpoint, never from a shared config.
- `literature-reference/document` searches the external literature index through `BaseESDAO`. Its field names come from that index (`cross_references.curie`, `short_citation`), not from this repo's annotations, and sorting uses `<field>.keyword`.

## When changing things

- Give each field set its own `filterName`. Two filters with the same `filterName` in one table overwrite each other.
- A new sort field also goes in `SORT_FIELDS`, and a new field set in `FIELD_SETS`, or users lose that sort or filter from their saved table settings. See `data-tables.md`.
- When removing a column or filter, remove its field set, filter config and `sortMapping` entry if nothing else uses them.
- If the field isn't indexed the way the UI needs, add the annotation or `includePaths` entry in the same change, and tell the user that the entity needs a reindex.
- In the pull request, say which fields you checked and how.
