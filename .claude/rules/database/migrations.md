---
paths:
  - "src/main/resources/db/migration/**"
---

# Database Migrations

Migrations are Flyway SQL files that run when the application starts. Outside dev mode Hibernate only validates the schema, so every new or changed table and column needs a migration. Hibernate doesn't check indexes or constraints, so a mismatch there goes unnoticed.

## Never edit an applied migration

Once a migration is on `alpha`, `beta` or `production`, don't edit, rename or delete it. Flyway doesn't rerun it, so the edit never reaches databases that already ran it. Write a new migration instead.

## Naming and numbering

Files are named `v0.X.0.N__short_description.sql`, in lower case with underscores.

For a migration going into `alpha`:

1. Run `git fetch --all`.
2. Find the highest `v0.X` on `origin/production`. The new migration uses the next minor version, `v0.(X+1).0.N`.
3. Make `N` higher than every `v0.(X+1).0.*` migration on `origin/alpha` and in all open pull requests. Don't fill gaps, because they can be reserved.
4. If another migration with the same or a higher number merges first, renumber yours.

For a hotfix going into `production`, use the next number after the latest migration on `origin/production` and in open pull requests into `production`.

List the latest migrations on a branch with:

```bash
git ls-tree --name-only origin/production src/main/resources/db/migration/ | sort -V | tail
```

## File header

Start with a comment that gives the ticket number, what the migration does and why. For data changes, also include:

- which environments are affected and roughly how many rows
- how long it takes, if the change is large
- what has to happen afterwards, such as a reindex or rerunning a load

## Schema changes

- Match the entity exactly. `columnDefinition = "TEXT"` means `text` in the migration, and a plain `String` means `varchar(255)`. Use `text` only for values that can be longer than 255 characters.
- Don't use `IF NOT EXISTS` on tables, columns, indexes or sequences. It hides a schema that isn't what you expected.
- Create sequences with `INCREMENT BY 50`.

## Indexes and constraints

- Give every foreign key an index, unless the column is already the primary key or covered by a unique constraint. Postgres doesn't create one for you. Prefer single-column indexes.
- Don't index a column that has a unique constraint or is the first column of one. The constraint already creates that index.
- When dropping a unique constraint, add a plain index if the column is a foreign key or is used for lookups.
- When renaming an index, drop the old one in the same migration.
- Declare every index and unique constraint on the entity too, with the same name (`@Index(name = ...)` and `@UniqueConstraint(name = ...)`).

Names:

| Type | Name |
|---|---|
| Index | `<table>_<column>_index`, leaving `_id` off the column |
| Foreign key | `<table>_<column>_fk` |
| Unique constraint | `<table>_<column>_uk` |

Postgres silently cuts names off at 63 characters. If a name would be longer, shorten the table part, use that same short prefix for every name on the table, and keep the column part in full.

### Inherited indexes

- Columns that live in a parent entity's table, such as `curie` or `primaryexternalid` in `reagent`, are indexed there. Don't index them again for the subclass.
- Columns and join tables inherited from a `@MappedSuperclass` are created per subclass, so the migration has to create their indexes. Use the name the superclass's `@Index` gives, or the name Hibernate generates if it has none. Don't make up a new name, and don't redefine the index on the subclass.

## Data changes

- Make data changes safe to run again, for example by guarding inserts with `WHERE NOT EXISTS`.
- Take ids from the table's sequence with `nextval`, and look up related rows by name or label. Never hardcode ids, because they differ between environments.
- Delete child rows before the rows they reference.
- Be careful with anything destructive or that locks a table for a long time, such as `DROP TABLE`, `DROP COLUMN`, `DELETE` or a very large update. Point it out to the user before adding it.
- Don't drop an index or key that a later statement in the same migration needs.
- If a change affects how a `uniqueId`, `curie` or lookup key is built, say what happens to the existing rows.
