---
paths:
  - "src/main/java/org/alliancegenome/curation_api/services/validation/**/*.java"
---

# Validators

A validator checks incoming data and copies it onto the entity. There are two kinds, and an entity that is both edited and loaded needs both:

| | UI validator | DTO validator |
|---|---|---|
| Name | `<Entity>Validator` | `<Entity>DTOValidator`, or `<Entity>FmsDTOValidator` for FMS files |
| Checks | Entities sent by the curation UI | Records from submitted files |
| Called from | The service's `create` and `update` | The service's `upsert` |
| Package | `services/validation/` | `services/validation/dto/`, or `dto/fms/` |
| Base class | `AuditedObjectValidator` or one of its subclasses | `AuditedObjectDTOValidator` or one of its subclasses |
| Field names in errors | Entity field: `dataProvider` | Field in the submitted file: `data_provider_dto` |
| When there are errors | `ApiErrorException(response)` | `ObjectValidationException(dto, response.errorMessagesString())` |

Associations are in the `associations/` folder of each package. Both kinds of slot annotation validator are in `dto/slotAnnotations/`.

## Tests

**A new validator, validation rule or load isn't finished until it has test files.** Read `.claude/rules/java/testing.md` before you start. It defines which fixture files are needed, their prefixes and where they go.

- DTO validators need a bulk load test with a fixture file for each condition.
- UI validators need an integration test of the endpoints, covering create, update, and missing, invalid and obsolete values.

## Writing a validator

- Extend the base class closest to the entity, such as `GenomicEntityDTOValidator`, `ReagentValidator` or `NameSlotAnnotationValidator`, and call its `validate...` method for the shared fields. Don't check those fields again.
- Look for a method in `BaseValidator` or `BaseDTOValidator` before writing a check. They cover related entities, identifiers, references, ontology terms, vocabulary terms, taxons, data providers and notes. Most have a `validateRequired...` version.
- Start each validation with a new `response`. The same validator is used for every record in a load, so errors from the previous record would carry over.
- Collect all the errors with `response.addErrorMessage(field, message)`, and throw once at the end. Don't stop at the first one, because users want to fix everything in one go.
- Use the messages in `ValidationConstants`, with the bad value in brackets where it helps: `INVALID_MESSAGE + " (" + curie + ")"`.
- Use the vocabulary and term set names in `VocabularyConstants`.
- Validate nested objects with their own validator, and add its errors to the parent's `response`.
- An empty optional field clears the stored value. Set it to `null` instead of skipping it.
- Queries and transactions follow the rules in `general.md`.
- Before making a check stricter, find out how many existing records would now fail. Tell the user, and say how curators can still save those records.
- Two submitted values can mean the same entity, such as a curie and a MOD identifier. Look for duplicates by the entity they resolve to, not by the submitted text.

## UI validators

- Load the entity from the database, copy the checked values onto it and return it. Don't save the object the UI sent.
- Reject obsolete values, unless the record already had that value. The `BaseValidator` methods do this if you pass them the current value.

## DTO validators

- Find the existing record first and update it, so that loading the same file twice doesn't create duplicates.
- The `BaseDTOValidator` methods don't check for obsolete values. Add that check if the load needs it.
- To skip something without failing the record, use `response.addWarningMessage(field, message)`. `validateOptionalEntities` does this for lists.
- To skip the whole record, throw `KnownIssueValidationException`. It's counted as skipped instead of failed. Use it only for records we know we don't want.
