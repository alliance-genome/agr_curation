---
paths:
  - "src/main/cliapp/src/**"
---

# UI Style

## Formatting

Prettier decides the formatting, using `src/main/cliapp/.prettierrc.yaml` and `.editorconfig`. Don't format by hand. After changing UI files, run `make prettier-check`, and fix problems with `make -C src/main/cliapp pretty`. Pull requests fail on formatting.

## Files and naming

- Use `.jsx` for files that contain JSX and `.js` for everything else.
- Name component files after the component, in `PascalCase`. Name hooks `useSomething.js`.
- Each page has its own folder in `containers/`, such as `genesPage/`, with an `index.js` that exports its pages. Keep code used by only one page in that folder, and move it to `components/`, `hooks/` or `utils/` when other pages need it.
- Put tests in a `__tests__` folder next to the code, named `*.test.js` or `*.test.jsx`.

## Components

- Write function components with hooks, not classes.
- Use named exports. Only page components (`*Page.jsx`) use a default export.
- Use PrimeReact components and PrimeFlex classes for controls and layout before writing custom ones or adding CSS.
- Check `components/` for an existing component before creating one. Use `GenericDataTable` for the main entity tables.
- Read `components/Editors/README.md` before adding or changing a form field, table editor or autocomplete. It explains the widget, field and editor layers and has step-by-step recipes.
- Describe shared components, hooks and helpers with a JSDoc comment, including `@param` for their props or arguments. The project doesn't use PropTypes.

## Data and state

- Call the API through a class or hook in `service/`. Don't call `fetch` directly, and don't add axios: `ApiClient` handles authentication, token refresh and errors.
- Load data with TanStack Query's `useQuery` and save it with `useMutation`.
- Use the names in `constants/Endpoints.js` for entity endpoints passed to shared services and searches.
- Use `useImmer` or `useImmerReducer` for nested form state.

## Matching the backend

The UI can only use what the API provides. Check these in the Java code before using a field, endpoint or parameter:

- The field is in the `@JsonView` of the endpoint you call. Otherwise it arrives empty, or is dropped when saving.
- A text filter needs `@FullTextField` on the field. Sorts, aggregations and multi-select filters need `@KeywordField`. Nested fields must also be in the parent's `includePaths`.
- The names in `constants/FilterFields.js` and the sort fields match the search field names exactly.
- If the backend has to change too, make both changes together and tell the user that the entity may need a reindex.

## Displaying text

- Render text that can contain formatting tags, such as `<sup>` in allele symbols, with `FormattingHtml`. Never use `dangerouslySetInnerHTML` directly, because `FormattingHtml` sanitizes the text first.

## Tests

- Tests use Vitest and React Testing Library. Run them with `make uitest`.
- Render components that use TanStack Query with `renderWithClient` from `tools/jest/utils`.
