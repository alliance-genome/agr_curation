---
paths:
  - "src/main/cliapp/src/**"
---

# General UI Rules

Formatting is covered in `style.md`. These are the rules that Prettier doesn't check.

## Layers

1. `routes.jsx` maps each URL to a page. Every page sits inside the `RequiredAuth` route and is wrapped in an `ErrorBoundary`.
2. Pages live in `containers/<name>Page/`. A page puts together the tables, forms and dialogs for one kind of entity.
3. Tables, forms and dialogs are built from the shared parts in `components/`: `GenericDataTable`, the editors in `components/Editors/`, and the cell templates in `components/Templates/`.
4. Data is read and written through `service/`: a service class for each entity, which extends `BaseAuthService`, and hooks such as `useGetTableData` that wrap TanStack Query around them.
5. Every request goes through `ApiClient`. For the services that extend `BaseAuthService` it adds the auth headers and retries once with a refreshed token after a 401. A failed request throws an error with `error.response`, and the caller decides how to show it.

- Components never call `fetch` directly, and the project doesn't use axios.
- Service classes only make requests. React state, toasts and form errors stay in the components and hooks that call them.

## Components

- Write function components with hooks, not classes.
- Use named exports. Only page components (`*Page.jsx`) use a default export, and the page folder's `index.js` re-exports them.

## Reuse before writing

- Look for an existing part first: components in `components/`, hooks in `hooks/`, helpers in `utils/`, table cell bodies in `components/Templates/`, and the details shown beside a form field (`additionalDataField`) in `components/FieldData/`.
- Use PrimeReact components and PrimeFlex classes for controls and layout before writing custom ones or adding CSS.
- Use `GenericDataTable` for the main entity tables. Its rules are in `data-tables.md`.
- Read `components/Editors/README.md` before adding or changing a form field, table editor or autocomplete. The rules that matter most are in `editors.md`.
- Don't copy code from one page to another. A helper that a second page needs moves to `utils/`, `hooks/` or `components/`. Never import it from the other page's folder.

## JSDoc

**Every exported component, hook, service method and helper has a JSDoc comment.** The project uses JSDoc instead of PropTypes.

- Start with what the thing is or does, in a sentence or two.
- Add `@param` with a type for each argument. For a component, document each prop as `props.<name>`.
- Add `@returns` with a type for hooks and functions that return something.
- Describe what the code does now. Don't mention tickets, earlier versions, or the code it replaced.
- For a shape used in several files, declare it once with `@typedef` and refer to it with `import('...')`, as `hooks/useSaveProgress.js` does with `SaveStep`.
- When a function's arguments or behavior change, update its JSDoc in the same change.

## Naming

- Names say what the code does. Don't use abbreviations or single-letter variables.
- Name booleans positively: `isEditable`, not `isNotEditable`.
- Name event handler props `on...` and the functions that handle them `handle...`.

## Data and state

- Call the API through a service class or hook in `service/`.
- Load data with TanStack Query's `useQuery` and save it with `useMutation`.
- Use the names in `constants/Endpoints.js` for entity endpoints passed to shared services and searches.
- Use `useImmer` or a reducer for nested form state.

## Matching the backend

The UI can only use what the API provides. Check these in the Java code before using a field, endpoint or parameter:

- The field is in the `@JsonView` of the endpoint you call. Otherwise it arrives empty, or is dropped when saving.
- Every filter, sort, aggregation and autocomplete field is in the search index of the endpoint it is sent to. The requirements and how to check them are in `filter-fields.md`.
- If the backend has to change too, make both changes together and tell the user that the entity may need a reindex.

## Errors

- Show a failed request to the user in a toast. Get its text with `errorMessageOf(error)` from `utils/utils.js`.
- Show field errors next to the field: on a detail page through `processErrors` in `utils/processErrors.js`, and in a table through its `errorMessages`.
- Never swallow a rejected request. Show it, or let it reach the caller.

## Displaying text

- Render text that can contain formatting tags, such as `<sup>` in allele symbols, with `FormattingHtml`. Never use `dangerouslySetInnerHTML` directly, because `FormattingHtml` sanitizes the text first.

## Making changes

- Fix the cause of a problem, not just the symptom.
- Don't add features nobody asked for.
- Don't mix a refactor with a change in behavior, unless the user asked for both.
- Remove code you make unused. Don't leave commented-out code behind.
- **Never commit a `console.log` added while debugging.**
- Before changing a shared component, hook or helper, check every page that uses it, and tell the user about anything that could break.

## Tests

- Tests use Vitest and React Testing Library. Run them with `make uitest`.
- Render components that use TanStack Query with `renderWithClient` from `tools/jest/utils`.
