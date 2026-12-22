---
paths:
  - "src/main/java/org/alliancegenome/curation_api/model/entities/**/*.java"
---

# Entities

## LinkML comes first

- Entities follow the LinkML schema in `agr_curation_schema`. Add a new class or field there first. If it isn't in the schema yet, stop and tell the user.
- Name each Java field after its LinkML slot, in camelCase: `expression_assay_curie` becomes `expressionAssayCurie`.
- Put `@AGRCurationSchemaVersion` on every entity. `min` is the released schema version the class needs, `max` is normally `LinkMLSchemaConstants.LATEST_RELEASE`, and `dependencies` lists the parent class.

## Class setup

- Extend the right base class instead of repeating its fields. Never redefine the fields of `AuditedObject` (`id`, `createdBy`, `dateCreated`, `internal`, `obsolete` and so on) or of any other parent.
- Use Lombok's `@Data`, with `@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)` and `@ToString(callSuper = true)`. Exclude lists and back-references from `@ToString`, because printing them triggers lazy loads or endless recursion.
- Use Lombok's constructor annotations instead of writing constructors by hand.
- Add `@Schema` with a name and description.
- Keep business logic out of entities. It belongs in the service.

## Columns

- The entity and the migration must agree. Every new or changed column, table, index or constraint needs a migration. Read `.claude/rules/database/migrations.md` before writing one.
- Use `@Column(columnDefinition = "TEXT")` only for values that can be longer than 255 characters. This includes `@ElementCollection` columns.
- Don't add `@Column` just to repeat a default.

## Relationships

- Choose the mapping for a join table by who owns the rows on the other end:
	- **Shared rows**, such as references or ontology terms: `@ManyToMany`. Removing one from the list deletes only the link.
	- **Rows that belong to one entity**, such as cross references: `@OneToMany(orphanRemoval = true)`, with a unique constraint on the join table's column for the other end. Removing one from the list deletes the row too. `@ManyToMany` would leave it orphaned.
	- **Exception:** leave out `orphanRemoval` when another field of the same entity can hold the same row, as `preferredCrossReference` does in `ExternalDataBaseEntity`. Removing it from the list would delete a row that is still in use. Cascade `REMOVE` instead, and have the validator delete the rows that neither field holds any more.
- Change an `orphanRemoval` list in place, with `clear()` and `addAll()`. Never set a new list on a loaded entity, because Hibernate throws an error. For cross references, use `CrossReferenceService.replaceInPlace`.
- Put cascade or `@OnDelete` on one side of a relationship only.
- Keep collections lazy. Don't use `FetchType.EAGER`.
- To force a lazy collection to load, call `.size()` on it in the service, not `Hibernate.initialize()`.

## Indexes and constraints

- Declare every index and unique constraint that a migration creates, using the same name: `@Index(name = ...)` in `@Table` or `@JoinTable`, and `@UniqueConstraint(name = ...)` in `@Table`.
- Don't add an `@Index` to a column that already has a unique constraint.
- Don't redefine indexes a parent class already declares, including through `@AssociationOverride`.
- For a unique constraint on an inherited column such as `primaryExternalId`, declare a named `@UniqueConstraint` on the subclass. Don't put `unique = true` on the parent's field, because that affects every subclass.

## JSON views

- Control what is returned with `@JsonView`, using the classes in `CurationView`. Plain fields normally use `FieldsOnly`, and lists use `FieldsAndLists` plus the entity's own view.
- If every field has the same view, put `@JsonView` on the class instead. Never put it on a setter. This is only for data classes: in the `*Interface` classes every endpoint method keeps its own `@JsonView`, even when they are all the same.
- Don't use `@JsonIgnore` to shape output. It's fine on helper getters that should never be serialized.
- Watch for loops, where a nested object leads back to the one being returned. Break them with a narrower view or `@JsonIgnoreProperties`.
- Before adding a lazy list to an existing view, check which endpoints use that view. Table searches can become much slower.
- Don't use `ForPublic` in new code.
- For lists that use `@JsonSerialize(using = FilterPrivateData.class)`, the public JSON view name has to end in `Document` or the full list is returned. When adding an association, check whether `FilterPrivateData.isPublic` also needs to check its target. See `FilterPrivateDataTest` for examples of what curators and the public should each see.

## Search

- Put `@Indexed` only on entities that have a table or an autocomplete in the UI.
- Annotate a field only if the UI filters or sorts on it. Displayed values come from the database, so they don't need an index.

| How the UI uses the field | Annotation |
|---|---|
| Text filter | `@FullTextField` |
| Sort, aggregation or multi-select filter | `@KeywordField` |
| Text filter and sort | Both |
| Only displayed, or not used | Neither |

- Name keyword fields `<field>_keyword`.
- `includePaths` in `@IndexedEmbedded` must match the field names exactly, including case. A filter on a field missing from the index makes the whole search fail.
- Don't rename a search field without updating the UI's filters and sorts.
- When a change affects what is indexed, tell the user that the entity needs a reindex.
