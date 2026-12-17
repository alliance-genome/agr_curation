---
paths:
  - "src/main/cliapp/src/components/Editors/**"
  - "src/main/cliapp/src/containers/**"
---

# Editors

**Read `components/Editors/README.md` before adding or changing a form field, table editor or autocomplete.** It has the full tables of widgets, strategies and layouts, and step-by-step recipes. These are the rules that matter most.

## Layers

| Layer | Folder | What it is |
|---|---|---|
| Widget | `widgets/` | The control itself: value in, value out. It knows nothing about tables, forms or validation |
| Field | `fields/` | `FormField` binds a widget to a detail page or dialog, and `TableField` to a table cell. Both show the field's errors |
| Per-surface editor | `text/`, `dropdown/`, `autocomplete/`, `dialog/` | A widget and a field put together for one column (`…TableEditor`) or one detail-page field (`…DetailPageEditor`) |

- Use an existing `…TableEditor` or `…DetailPageEditor` when one fits. Otherwise put a widget in a `FormField` or `TableField`.
- Edit an entity's fields with a widget, not with a PrimeReact input used directly in a page, form or column. If no widget has the option you need, add it to the widget.
- A widget's `onChange` is called with the new value, never with an event.
- Keep tables, forms and validation out of widgets.
- A widget that holds what it shows uses `useSyncedState`, which resets whenever the value it follows changes identity. Pass it a primitive or a stable value, or it throws away the user's edits on every render.

## Forms

- Wrap each field in `FormField`, and spread the binding it passes onto the widget: `{(binding) => <TextInput {...binding} />}`.
- Spread one of the layouts from `fields/fieldLayouts.js` onto each field instead of passing column sizes: `DETAIL_FIELD_LAYOUT`, `WIDE_DETAIL_FIELD_LAYOUT`, `NEW_ANNOTATION_FIELD_LAYOUT` or `DIALOG_FIELD_LAYOUT`.
- Pass one `errors` object, keyed by field: the server's errors merged with the client's, with the client's last.

## Table cells

- **In a `GenericDataTable` column, `field` must be the property its editor writes.** The main tables store the edited value under the column's `field`. Put a dotted display path on `columnKey` instead. The other column keys are in `data-tables.md`.
- A `TableField` reads and writes through the strategy from the nearest `TableEditorProvider`, and throws an error without one unless it is given a `strategy` prop. `GenericDataTable` sets one up. Any other table with editors needs one above it, with the strategy that matches where its rows live:

| Strategy | Rows live in |
|---|---|
| `usePrimeRowEditStrategy` | The main data tables, in PrimeReact row-edit mode |
| `useLocalRowsStrategy` | A copy in local state, handed back on save, as in edit dialogs |
| `useDataKeyRowsStrategy` | A reducer or other state the caller owns, as in New Entity forms |

- Use `read` and `write` on `TableField` when the widget's value differs from what the row stores. Don't convert the value inside the widget.

## Autocomplete searches

- Put an entity's searches in `autocomplete/<entity>/utils.js` or `utils.jsx`: a config with `endpoint`, `autocompleteFields`, `filterName` and optionally `otherFilters`, and a search built from it with `buildSearchFn`.
- Use the same config for the table column and the form field, so both search the same way.
- Take `autocompleteFields` from `AUTOCOMPLETE_CONFIGS` in `constants/FilterFields.js` with `getAutocompleteFields`. Every field must be in the endpoint's search index, as `filter-fields.md` describes.
- Every search goes through `autocompleteSearch`, which leaves out obsolete entries, except for literature references. Don't add an `obsoleteFilter` of your own.
- When a filter isn't known until the search runs, such as the curator's species, make `otherFilters` a function.
- **A new table autocomplete column needs an entry in `autocomplete/__tests__/tableSearchPayloads.test.jsx`**, which checks the exact request each column sends.

## Keeping the README current

When you add a widget, strategy, layout, per-surface editor folder or test helper, add it to `components/Editors/README.md` in the same change.
