---
paths:
  - "src/main/java/org/alliancegenome/curation_api/jobs/**"
  - "src/main/java/org/alliancegenome/curation_api/services/loads/**"
  - "src/main/java/org/alliancegenome/curation_api/model/entities/bulkloads/**"
  - "src/main/java/org/alliancegenome/curation_api/model/ingest/**"
---

# Bulk Loads

## Load sources

| Entity | Source | Trigger |
|---|---|---|
| `BulkManualLoad` | MOD data managers (DQMs) submit to `POST /api/data/submit` | The submission |
| `BulkFMSLoad` | FMS, looked up by `fmsDataType` and `fmsDataSubType` | Cron schedule or forced run |
| `BulkURLLoad` | External `bulkloadUrl` (ontologies and other outside data) | Cron schedule or forced run |

Manual submissions are multipart forms keyed `{BackendBulkLoadType}_{BackendBulkDataProvider}`, for example `GENE_MGI`. The key is split on its last underscore.

## Flow

1. A source processor (`BulkLoadManualProcessor`, `BulkLoadFMSProcessor` or `BulkLoadURLProcessor`) saves and gzips the file.
2. `BulkLoadProcessor.processFilePath` computes the MD5, finds or creates the `BulkLoadFile`, creates a `BulkLoadFileHistory` and fires `PendingLoadJobEvent`.
3. `JobScheduler` picks up the pending event and fires `StartedLoadJobEvent`.
4. `StartLoadProcessor` syncs the file with S3 and calls `BulkLoadJobExecutor`.
5. `BulkLoadJobExecutor` routes by `BackendBulkLoadType` to the type-specific executors, which validate and persist the records.

An FMS load asks the FMS for the latest file of its data type and subtype. It fails unless it gets exactly one, so "Issue pulling files from the FMS" usually means the FMS has no such file, or the type or subtype is wrong.

A file whose MD5 is already known is not loaded again unless the load is forced.

## Status

`{SCHEDULED|FORCED|MANUAL}_PENDING` → `_STARTED` → `_RUNNING` → `FINISHED` or `FAILED`. Transitions are in `JobStatus.getNextStatus()`.

## Tracking

- `BulkLoadFileHistory`: one run of a file, with its status, times and record counts.
- `BulkLoadFileException`: one failed record within a run.
- `BulkLoadGroup`: groups related loads.

## Writing an executor

- Extend `LoadFileExecutor` and use its `runLoad` and `runCleanup`. Copy the structure of a similar executor instead of writing your own loop.
- `BulkLoadFileDAO`, `BulkLoadFileHistoryDAO` and `BulkLoadFileExceptionDAO` manage the state of the load, so executors can use them. Everything about the data being loaded goes through its service, including getting the existing ids before a cleanup.
- Put `@Transactional` on the service's `upsert`, so each record is saved in its own transaction. Don't put it on the DTO validator, either instead or as well, and don't wrap the whole load in one transaction.
- **A new load isn't finished until it has test files.** Read `.claude/rules/java/testing.md` before you start. It defines which fixture files are needed. The validator rules are in `validators.md`.

## Cleanup

Cleanup removes records that were in the database before the load but aren't in the new file.

- Only run it when `runLoad` returned `true`. Otherwise a bad or partial file could delete good data.
- `runLoad` returns `false` when there was nothing to load, so an empty file never deletes anything. An executor with its own load loop has to do the same.
- An executor with its own load loop that counts its records under the default `Records` count checks `isSafeToCleanUp(history)` instead. It stops the cleanup when nothing was loaded or more than 25% of the records failed.
- Limit the existing ids to the data this load owns, such as one data provider. Anything else in that list gets deleted.
- Deletes and failed deletes are counted in `BulkLoadFileHistory`. `runCleanup` does this for you.

## Errors

- A bad record doesn't stop the load. Report it with `addException`, count it as failed and continue. `runLoad` does this, and by default stops the load when the failure rate gets too high. A load that stops this way is marked as failed and its cleanup doesn't run.
- Don't call `failLoad` for a bad record. It marks the whole load as failed, so it's only for a file that can't be read or processed at all.
- Save the full chain of causes with `unwrapExceptionMessage(e)`, not just `e.getMessage()`.
- Keep the existing `try`/`catch` blocks and the `updateHistory` and `updateExceptions` calls when changing an executor.

## Submitted files

- Ignore unknown properties in submitted files. Never reject them, fail on them or warn about them.
- Renaming or removing a DTO field breaks files that MODs already produce. Tell the user, so the MODs can be told first.

## Load order

Some loads depend on others, and a Gene load removes cross-references that other loads added. Check "Load Order Dependencies" in `README.md`.
