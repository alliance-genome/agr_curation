---
paths:
  - "src/main/cliapp/src/**/__tests__/**"
  - "src/main/cliapp/src/tools/jest/**"
  - "src/main/cliapp/src/**/__mocks__/**"
---

# UI Testing

## Running tests

- Tests use Vitest, React Testing Library and jsdom. `make uitest` runs them all.
- To run one file, use `npx vitest run <path>` from `src/main/cliapp`.
- `tools/jest/setupTests.js` is loaded before every test file by `vite.config.js`. It silences `console.error` and `console.warn`, so React's warnings don't show while you debug a failure.
- Report failures with their cause. **Never change an assertion, loosen a wait or remove a test just to make it pass.**
- The page tests are slow, and one can time out when the whole suite runs on a busy machine. Run a failing file on its own before deciding it is a real failure.

## Stubbing the API

- Stub the service classes with `vi.mock`, and set what each method returns with `mockResolvedValue` or `mockRejectedValue`. Copy the setup of a similar test, such as `containers/allelesPage/__tests__/AlleleDetailPage.test.jsx` and its `alleleServiceMocks`.
- `vi.mock` is hoisted above the test file's code. Declare the `vi.fn` stubs a factory uses with `vi.hoisted`, as `alleleServiceMocks.js` explains, or import the component with `await import` after the mocks.
- Stub every service the component creates, including `SearchService` for its autocompletes. An unstubbed one sends a real request that can fail a later test.
- For the vocabulary and term-set hooks, call `vi.mock('<path>/service/useControlledVocabularyService')` or `useVocabularyTermSetService` with no factory. That uses the mocks in `service/__mocks__`, and `vocabularyTermsFor` and `termSetTermsFor` give their terms.
- Don't serve test data through the MSW handlers in `tools/jest/commonMswhandlers.js`. The API client's requests don't reach them, so a test written that way runs against an empty page.
- A rejected request has the shape the code reads: `{ response: { status, statusText, data: { errorMessage, errorMessages } } }`.

## Helpers

Check for a helper before writing one:

| Helper | For |
|---|---|
| `tools/jest/utils.jsx`: `renderWithClient` | Rendering anything that uses TanStack Query |
| `components/Editors/widgets/__tests__/widgetTestUtils.js` | A widget on its own |
| `components/Editors/__tests__/editorTestUtils.jsx`: `makeEditorOptions`, `renderInTable` | A table editor under the main tables' strategy |
| `tools/jest/newEntityFormTestUtils.jsx` | A New Entity form, by its labels, with `resolvedCreate` and `rejectedCreate` |
| `tools/jest/detailFieldTestUtils.jsx` | A detail page field, by its label |
| `containers/<page>/__tests__/*TestUtils.jsx` | One page's fixtures and waits, such as `alleleTestUtils.jsx` |

## Writing tests

- Find elements as a user would: by role, label or text. Use `getByTestId` or CSS selectors only when there is no other way.
- Wait for what the user sees with `findBy...` or `waitFor`, not with fixed delays.
- Assert what was sent as well as what is shown: check the arguments a stubbed service method was called with.
- A test must fail when the behavior it covers breaks. Check this by breaking the code once.
- Restore spies in `afterEach`, not at the end of the test, so a failing assertion doesn't leak them into the next test.

## What needs a test

- A new or changed editor, widget, search, form field or table column.
- A new table autocomplete column, in `components/Editors/autocomplete/__tests__/tableSearchPayloads.test.jsx`.
- A change to how a detail or create page saves, including its lists and their errors.
- A bug fix, with a test that fails without the fix.
