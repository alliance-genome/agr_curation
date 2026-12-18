---
name: opensearch
description: Query the OpenSearch clusters behind curation's search, read-only. Use to look at an index's mapping or documents, find out why a search or filter in the curation UI returns the wrong records, compare local, alpha, beta and production, or check cluster health. Not for the public website's search, which uses separate Elasticsearch clusters.
argument-hint: "[question or query]"
allowed-tools: Read, Grep, Glob, Bash(curl -s *), Bash(jq *)
---

# OpenSearch

Answer the question by querying the clusters with `curl`. If there are no arguments, ask what to look for.

## Clusters

| Environment | Variable |
|---|---|
| Local | `OS_LOCAL_URL` |
| Alpha | `OS_ALPHA_URL` |
| Beta | `OS_BETA_URL` |
| Production | `OS_PRODUCTION_URL` |

- The variables come from `.claude/settings.local.json`. If one is empty, ask the user to set it up as described under "Claude Code OpenSearch access" in `README.md`.
- Use the environment the question is about. If it doesn't say, use alpha, and say so in the answer.
- Never write a real hostname into a committed file.

## Read only

- Only send `GET` requests, and `POST` to `_search`, `_count`, `_analyze`, `_validate/query` or `_explain`. Never create, change or delete anything, even if you are asked to. Indexes are only changed by the application.
- These are live clusters. Set a `size` on every search, 10 unless more is needed, and list only the fields you need in `_source`. Documents can be very large.

## Indexes

- Each `@Indexed` entity has its own index, named after the class in lower case with a number at the end, such as `allele-000001`. Use the alias that ends in `-read`, such as `allele-read`. The name without an ending doesn't exist.
- List them with `curl -s "$OS_ALPHA_URL/_cat/indices?v&s=index"`. Environments can have different indexes, because each only has what has been deployed and reindexed there.
- Fields come from the Hibernate Search annotations on the entities. `.claude/rules/ui/filter-fields.md` explains how a field path follows from them.
- Most text fields have two versions. `<field>` is split into parts for searching, and `<field>_keyword` holds the whole value, for exact matches and sorting.
- PostgreSQL is the source of the data. If a document is wrong, compare it with the database: either the record is wrong, or the index is out of date and needs a reindex.

## Examples

```bash
# Mapping of one field
curl -s "$OS_ALPHA_URL/allele-read/_mapping" | jq '.[].mappings.properties.alleleSymbol'

# One record by its id
curl -s -H 'Content-Type: application/json' "$OS_ALPHA_URL/allele-read/_search" -d '{
	"size": 1,
	"_source": ["curie", "primaryExternalId", "alleleSymbol.formatText"],
	"query": { "term": { "primaryExternalId_keyword": "MGI:1856425" } }
}' | jq '.hits'

# How a field splits a value, to explain why a search does or doesn't match
curl -s -H 'Content-Type: application/json' "$OS_ALPHA_URL/allele-read/_analyze" -d '{
	"field": "alleleSymbol.formatText",
	"text": "Pax6<Sey>"
}' | jq -c '[.tokens[].token]'
```

For an unexpected ranking, add `"explain": true` to the search.

## Report

- Start with the answer, and name the environment for every number.
- Show the query that proves it, with the variable and not the hostname.
- Say what you couldn't check. Don't present a guess as a fact.
