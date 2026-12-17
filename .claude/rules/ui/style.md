---
paths:
  - "src/main/cliapp/src/**"
---

# UI Style

Formatting and file naming are covered here. The other UI rules are in `general.md`.

## Formatting

Prettier decides the formatting, using `src/main/cliapp/.prettierrc.yaml` and `.editorconfig`. Don't format by hand. After changing UI files, run `make prettier-check`, and fix problems with `make -C src/main/cliapp pretty`. Pull requests fail on formatting.

## Files and naming

- Use `.jsx` for files that contain JSX and `.js` for everything else.
- Name component files after the component, in `PascalCase`. Name hooks `useSomething.js`.
- Each page has its own folder in `containers/`, such as `genesPage/`, with an `index.js` that exports its pages. Keep code used by only one page in that folder, and move it to `components/`, `hooks/` or `utils/` when other pages need it.
- Put tests in a `__tests__` folder next to the code, named `*.test.js` or `*.test.jsx`.
