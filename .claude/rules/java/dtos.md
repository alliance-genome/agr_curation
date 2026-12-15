---
paths:
  - "src/main/java/org/alliancegenome/curation_api/model/ingest/**/*.java"
---

# DTOs

DTOs are the objects that submitted files are read into.

## LinkML DTOs

- They follow the LinkML schema in `agr_curation_schema`, like entities. Add a new class or field there first. If it isn't in the schema yet, stop and tell the user.
- The `@JsonProperty` value is exactly the LinkML slot name, and the Java field is its camelCase form: `@JsonProperty("clonality_name") private String clonalityName`.
- Put `@AGRCurationSchemaVersion` on the class. Keep `min` and `max` accurate, and only use released schema versions. A load rejects files outside that range.
- Extend the DTO that matches the entity's parent, such as `ReagentDTO` for a reagent. Don't repeat its fields.

## FMS DTOs

DTOs in `dto/fms/` follow the format of the FMS file, not LinkML. Their field names match the names in the file.

## All DTOs

- Keep them to fields only. Checks belong in the validator, and other logic in the service.
- If every field has the same `@JsonView`, put it on the class instead.
- End the class name with `DTO`, and never use `DTO` in the name of an entity.
- Renaming or removing a field breaks files that MODs already produce. See "Submitted files" in `bulk-loads.md`.
