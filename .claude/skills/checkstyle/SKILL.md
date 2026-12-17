---
name: checkstyle
description: Run the code style checks for this repo, checkstyle for the Java code and Prettier for the UI, and fix the violations. Use after changing Java or UI files, before opening a pull request, or when a style check fails on a pull request.
argument-hint: "[java|ui]"
allowed-tools: Bash(make checkstyle), Bash(make prettier-check), Bash(make -C src/main/cliapp pretty)
---

# Checkstyle

Run both checks, unless the arguments name only `java` or `ui`. Run every command from the repo root.

## Java

1. Run `make checkstyle`.
2. If it reports violations, fix each one in the Java file. Each `[ERROR]` line gives the file, line number, message and check name.
3. Run `make checkstyle` again, and repeat until it passes.

The conventions are described in `.claude/rules/java/style.md`.

## UI

1. Run `make prettier-check`. This is the same check that runs on pull requests.
2. If it lists files, run `make -C src/main/cliapp pretty` to fix them.
3. Run the check again to confirm it passes.

If `src/main/cliapp/node_modules` is missing, run `npm ci` in `src/main/cliapp` first so the project's own Prettier version is used.

## Report

Say whether each check passed, which files changed and what was fixed. If a command fails for another reason, such as a Maven or npm error, report that instead of changing code.

## Rules

- Only fix what the checks report. Don't reformat or refactor the surrounding code.
- Keep behavior the same. If a fix would change what the code does, such as replacing `==` with `equals` or adding a `break` to a `switch` case, point it out in the report.
- Don't edit `checkstyle.xml` or the Prettier config, and don't suppress a check to make it pass. If a violation can't reasonably be fixed, explain why and ask.
- Don't commit the changes.
