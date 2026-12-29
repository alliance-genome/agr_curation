---
paths:
  - "src/main/cliapp/src/containers/**/*Table.jsx"
  - "src/main/cliapp/src/containers/ontologies/GeneralOntologyComponent.jsx"
  - "src/main/cliapp/src/components/GenericDataTable/**"
  - "src/main/cliapp/src/components/Filters/**"
  - "src/main/cliapp/src/service/TableStateService.js"
  - "src/main/cliapp/src/service/useGetTableData.js"
  - "src/main/cliapp/src/service/useGetUserSettings.js"
  - "src/main/cliapp/src/service/SearchService.js"
  - "src/main/cliapp/src/constants/SortFields.js"
---

# Data Tables

Every main entity table is a `GenericDataTable`. It already does the paging, sorting, filtering and row editing, so a new table normally needs only its columns and a few props. `SpeciesTable.jsx` is a complete simple example, `AllelesTable.jsx` adds delete, deprecate, duplicate, details and a header button, and `DiseaseAnnotationsTable.jsx` uses nearly every option.

The field names a table sends for filters and sorts must be in the search index. Read `filter-fields.md` before adding or changing a column.

## What a table component sets up

1. `columns`, built in `useMemo`.
2. The default state: `getDefaultTableState(tableKeyName, columns, DEFAULT_COLUMN_WIDTH, defaultFilters)` from `service/TableStateService.js`, also in `useMemo`.
3. The saved state: `useGetUserSettings(initialTableState.tableSettingsKeyName, initialTableState)`, which returns `settings` as `tableState` and `mutate` as `setTableState`.
4. The rows: `useGetTableData({ tableState, endpoint, searchService, setEntities, setTotalRecords, toast_topleft, sortMapping, fixedFilters })`.
5. A `useMutation` that saves one row through the entity's service.
6. State for the rows, the total and `errorMessages`.
7. Two `Toast` components that the table renders itself, with refs `toast_topleft` and `toast_topright`. `GenericDataTable` shows its messages through these.
8. `<GenericDataTable ... />` with all of the above, including `toasts={{ toast_topleft, toast_topright }}`, `errorObject={{ errorMessages, setErrorMessages }}`, `defaultColumnWidth` and `fetching`.

Copy this from a similar table instead of writing it from scratch.

## Columns

| Key | Meaning |
|---|---|
| `header` | The column title. It is also the column's name in the saved settings (see below) |
| `field` | The property the column shows and, when it has an editor, the property the editor writes |
| `columnKey` | A dotted path, such as `dataProvider.abbreviation`, used as the sort name instead of `field`. Set it when `field` is an object. Also the key for the column's width |
| `sortField` | Overrides the sort name. The name sent is `sortField`, then `columnKey`, then `field` |
| `sortable` | Whether the column can be sorted |
| `filterConfig` | An entry from `FILTER_CONFIGS` in `constants/FilterFields.js`. It decides the filter control and the fields the filter searches. The column's own names play no part in filtering |
| `body` | How a cell is shown. Use a template from `components/Templates/` |
| `editor` | `(editorOptions) => <SomeTableEditor editorOptions={editorOptions} ... />`. Rules are in `editors.md` |

## What `GenericDataTable` already does

Don't build any of these again in a table:

- Paging, multi-column sort, the filter row, and column reordering, resizing and hiding.
- Reset Table and the MOD default reset. Saving the settings is done by `useGetUserSettings`, which the table sets up.
- Row editing: Save and Cancel, the row's errors, and the toasts and exception dialog when a save fails.
- Edit mode: it works out `isInEditMode` from the open rows. While a row is open, it turns off paging, sorting, the filters, the column picker, the reset buttons, and the delete, duplicate and details actions. Don't keep edit mode state in the table component.
- The delete or deprecate dialog, the duplicate button and the link to the details page.
- Graying out obsolete rows.

| Prop | Use |
|---|---|
| `tableName` | Shown as "`<tableName>` Table" |
| `toasts`, `errorObject`, `fetching` | The table's toasts, its row errors, and whether rows are loading. Every table passes them |
| `defaultColumnWidth` | The width every column returns to on Reset Table |
| `defaultFilters` | The filters Reset Table returns to (see below) |
| `isEditable` | Shows the row editor column. Without it there is no delete or duplicate column either |
| `mutation` | The row save. It gets the edited row |
| `curieFields`, `idFields` | Fields sent as only `{ curie }` or `{ id }` when a row is saved, instead of the whole nested object |
| `deletionEnabled`, `deletionMethod` | Adds the delete column. `deletionMethod(entity)` returns `{ isError, message }`, as `DeletionService.delete` does |
| `deprecateOption` | Lets the delete dialog deprecate instead. Deprecating saves the row with `obsolete: true` through `mutation` |
| `duplicationEnabled`, `handleDuplication` | Adds the duplicate column. `handleDuplication(rowData)` opens the create page, or the create dialog, filled in from the row |
| `hasDetails` | Adds the link to the details page. Use `detailsEndpoint` and `getDetailsIdentifier` when the page's route or identifier differ from the search endpoint's |
| `headerButtons` | `(isInEditMode) => buttons` for the table header, such as "New Allele" |
| `modReset` | Shows the MOD default reset. Only for tables that have an entry in `modTableSettings`, which today is only Disease Annotations |
| `dataKey` | The row key, `id` by default |

## Filters and sorting

- `defaultFilters` are part of the table settings. Users see them and can remove them. Pass them to both `getDefaultTableState` and `GenericDataTable`, so that Reset Table brings them back.
- `fixedFilters`, passed to `useGetTableData`, are sent with every search but never shown, so users can't remove them. Use them for a table limited to one entity's records, such as the sample annotations of one dataset on `HTPExpressionDatasetAnnotationDetailPage`.
- `sortMapping` adds tie-break sorts: `{ 'diseaseAnnotationSubject.symbol': ['diseaseAnnotationSubject.name', 'diseaseAnnotationSubject.primaryExternalId'] }` sorts by the other fields, in the same direction, after the one clicked.

## Behavior to watch for

- **The column `header` is the column's name in every user's saved settings**, and in `modTableSettings` in `TableStateService.js`. Renaming a header makes it look like a new column to every user with saved settings: it moves to the end of the table and is shown even if they had hidden it, and the MOD defaults stop listing it. Change a header only on purpose, and update `modTableSettings` with it.
- **A sort or filter not listed in the constants is removed from the saved settings when they are loaded.** Add every new sort field to `SORT_FIELDS` in `constants/SortFields.js`, and every filter's field set to `FIELD_SETS` in `constants/FilterFields.js`. Otherwise users lose that sort or filter on their next visit.
- Settings are saved under `tableSettingsKeyName`, `<tableKeyName>TableSettings`, in local storage and on the server for each user. Don't change the `tableKeyName` of an existing table, because users lose their settings.
- `tableName="Disease Annotations"` turns on a check, before a row is saved, that the subject and SGD strain background were picked from the suggestions. It reports through `uiErrorMessages` and `setUiErrorMessages`, so that table passes both in `errorObject`. Don't rename it.
- A column's `field` must be the property its editor writes. See `editors.md`.
- A failed row save keeps the row in edit mode, shows the response's `errorMessage` in a toast and puts its `errorMessages` on the row's fields. A failed response with no `errorMessage` is shown whole in the exception dialog instead.

## Other tables

Use a plain PrimeReact `DataTable` only for tables inside a page, form or dialog, such as a detail page's list of cross references. A table with editors needs a `TableEditorProvider` above it, in the table itself or in the form that renders it. Which strategy to use is in `editors.md`.
