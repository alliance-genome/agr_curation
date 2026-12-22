---
paths:
  - "src/**/*.java"
---

# General Java Rules

Formatting is covered in `style.md`. These are the rules that checkstyle doesn't check.

## Layers

1. Endpoints are defined in the `*Interface` classes: path, HTTP method, parameters and JSON view.
2. Controllers implement those interfaces.
3. Controllers inject the services and call them. They contain no business logic and never call a DAO. Naming the DAO as a type parameter of a base controller is fine.
4. Services hold the business logic. They work with a DAO directly, or through a helper. A validator is one kind of helper.

- Controllers are always `@RequestScoped`. Write the annotation on every controller.
- Services are `@RequestScoped` too, unless they hold data that has to be shared across requests, such as a cache. Only then make the service `@ApplicationScoped`, and never the controller.
- Several requests use an `@ApplicationScoped` service at the same time, so its shared data must be thread-safe, and nothing about a single request can be kept in its fields.
- A shared cache needs a way to refresh, and a limit on its size if it can keep growing.
- DAOs are always `@ApplicationScoped`. They must not keep any data from a request in their fields.
- Avoid injecting a DAO into another DAO. Combine them in the service.
- Each layer has base classes that do most of the work. They are described in `base-classes.md`.
- Queries go in the DAO, not in services or helpers.
- Validators are injected. Make other helpers static or create them with `new`. Validators are described in `validators.md`.
- Executors run the bulk loads and call services in the same way. They only call the DAOs that track the load, such as `BulkLoadFileDAO`: `GeneExecutor` uses `GeneService`, never `GeneDAO`.
- Keep business logic out of entities and DTOs.
- Put `@Transactional` on the service method, including `upsert`. Everything that writes to the database should go through a service.
- Don't repeat `@Transactional` on a validator or helper that the service calls. The only reason to have it there is another caller that can't go through the service. In that case, add a comment naming that caller.

## Reuse before writing

- Look for existing code first, especially in the `base` packages of `controllers`, `services` and `dao`. Don't override a method just to repeat what the base class does.
- Don't copy logic from one class to another. Move it somewhere both can use it.
- Navigate between entities (`cassette.getCassetteComponents()`) instead of writing a new query. When you do need to look something up, use `findByParams` or `searchByParams` before writing a query of your own, and avoid native SQL.
- Use `new RestDefaultObjectMapper().getMapper()` for JSON. Never create another `ObjectMapper`, `JsonMapper` or `YAMLMapper`.
- Don't invent annotations or marker interfaces to switch behavior on or off.

## Symbols and names

Symbols and names of genes, alleles and other entities come in two forms:

| Field | Example | Use for |
|---|---|---|
| `formatText` | `Prrc2b<Gt(E174G09)Wrst>` | Matching, comparing and building keys |
| `displayText` | `Prrc2b<sup>Gt(E174G09)Wrst</sup>` | Showing on a page |

A `<sup>` tag in `formatText` is a mistake in the submitted data. Report it, and don't correct the stored value.

## Naming

- Names say what the code does. Don't use abbreviations or single-letter variables.
- Follow the existing pattern for the type: `<Entity>Service`, `<Entity>DAO`, `<Entity>Executor`, and `...Helper` for helpers.
- Name booleans positively: `isRunning`, not `isNotRunning`.
- When a method's parameter or behavior changes, rename the method to match.
- Avoid several boolean parameters in a row, such as `validate(entity, true, false, true)`. Use separate methods or an enum.
- URL paths are lower case.

## Imports and class layout

- Always import a class and use its simple name. Never write the full package name in the code, including in tests, casts, generics and method signatures. The only exception is two classes with the same simple name in one file.
- Put fields and constants at the top of the class.
- Give each class one responsibility. A new converter or translator gets its own class.
- Use `Map`, `List` and `Set` in method signatures, not `HashMap` or `ArrayList`, and `java.time` types for dates.

## Constants and configuration

- Use the existing constants in the `constants` package, such as `VocabularyConstants`. If a literal is used in more than one class, add a constant there and replace the other uses.
- Take lists of allowed values from vocabularies, and species and data providers from their entities. Don't hardcode them or create an enum for them.
- Get external values from where they are defined, such as MATI, the resource descriptors or the ontology. Don't copy them into the code or insert them by hand.
- Keep related settings the same across similar classes, such as timeouts and batch sizes, unless there is a reason not to.
- Read settings with `@ConfigProperty`, and add the default to `application.properties.defaults`.

## Errors

- Never swallow an exception. Handle it, or let it reach the caller.
- Throw the project's own exceptions from the `exceptions` package, such as `ApiErrorException` or `ObjectValidationException`, instead of `RuntimeException`.
- When saving or logging an error, keep its cause, not just `e.getMessage()`.

## Logging

- Log with `io.quarkus.logging.Log`, or the logger the class already has.
- **Never commit `System.out.println`, `System.err.println` or `printStackTrace`**, including in tests. Remove any you added while debugging.
- **Never put `Log.info()` in a loop that can run thousands of times**, or in a method called from one, such as a service's `upsert` or a validator. Use `Log.debug()` there, or log one summary after the loop.
- To show the progress of a long loop, use `ProcessDisplayHelper`. It logs at most once every 30 seconds by default, however many records there are.

## Performance

- Don't load full objects just to check that they exist or to get their ids. Use a count or `findIdsByParams`.
- Don't run a query for each item in a loop when one query can fetch them all.
- Use a `Set` or `Map` for repeated lookups, not a search through a list.
- Limit how much an endpoint can return, with a page size or a narrower view.
- Load everything a response needs inside the service's transaction. Don't rely on lazy loading while the JSON is being written.
- Don't read the same file or load the same entity twice, and don't search with `LIKE` when there is an id to look up.

## API changes

- Tell the user about anything that changes for callers: renamed or removed fields, parameters and endpoints, different return types, and different paging or `totalResults`.
- For a `PUT`, say whether a field or list that is missing or `null` keeps the stored value or clears it.
- When a change affects how a `uniqueId`, `curie` or lookup key is built, say what happens to the existing records, and add a test showing that they are still found.

## Making changes

- Fix the cause of a problem, not just the symptom.
- Don't add features nobody asked for.
- Don't mix a refactor with a change in behavior, unless the user asked for both.
- Remove code you make unused. Don't leave commented-out code or empty stub methods.
- If a rule or fix applies to several similar classes, such as a group of validators, apply it to all of them or tell the user which ones you left out.
- Before changing a base class, shared helper, JSON view or API response, check what uses it, including the UI and the `agr_java_software` indexers. Tell the user about anything that could break.
