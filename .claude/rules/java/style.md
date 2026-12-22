---
paths:
  - "src/**/*.java"
---

# Java Style

`checkstyle.xml` is the source of truth for these rules, and it covers test code too. After changing Java files, run `make checkstyle` and fix every violation. Pull requests fail on violations.

## Formatting

- Indent with tabs, never spaces. This includes SQL and JSON inside text blocks.
- No trailing whitespace.
- Never use more than one space between tokens, so don't line up code in columns.
- The line length limit is very high. Don't wrap code just to shorten it.
- When an expression does span lines, start the new line with the operator.
- Put spaces around operators and after commas and casts, but not just inside parentheses.

## Braces and blocks

- Use braces on every `if`, `else`, `for`, `while` and `do` body, even for a single statement.
- Put the opening brace at the end of the line, and `else`, `catch` and `finally` on the same line as the closing brace.
- Don't leave a block empty. If a `catch` is empty on purpose, put a comment in it saying why.

## Comments

- Wrap block comments (`/** ... */` and `/* ... */`) at 120 columns, counting the indentation.
- Keep a `//` comment on one line. If it doesn't fit in 120 columns, make it a block comment instead of wrapping it.
- Use `/** ... */` above a class, method or field, and `/* ... */` inside a method.
- In a list, keep one item per line.

## Statements and declarations

- One statement per line, and one variable per declaration.
- Don't assign inside another expression.
- Don't set fields to their default value (`null`, `0`, `false`).
- Remove unnecessary parentheses.
- Simplify boolean logic: `if (active)` instead of `if (active == true)`, and `return condition;` instead of an `if`/`else` that returns `true` or `false`.
- In a `switch`, put `default` last and don't fall through from one case to the next.
- Write `String[] names` instead of `String names[]`, and `1L` instead of `1l`.

## Correctness

- Compare strings with `equals`, never `==`.
- Override `equals` and `hashCode` together.
- Don't declare `throws RuntimeException` or `throws Error`.
- Never use `System.out.print`. See "Logging" in `general.md`.

## Imports and modifiers

- Remove unused and duplicate imports.
- Leave out redundant modifiers, such as `public` on interface methods.

## Naming

- Classes, interfaces and enums: `UpperCamelCase`.
- Methods, fields, parameters and local variables: `lowerCamelCase`, with no underscores.

## Suppressing a check

Fix the code instead where possible. If a check really has to be turned off, wrap only the affected lines in `// CHECKSTYLE.OFF: CheckName` and `// CHECKSTYLE.ON: CheckName`.
