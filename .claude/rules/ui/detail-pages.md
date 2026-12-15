---
paths:
  - "src/main/cliapp/src/containers/**/*DetailPage.jsx"
  - "src/main/cliapp/src/containers/**/*CreatePage.jsx"
  - "src/main/cliapp/src/containers/**/*Form.jsx"
  - "src/main/cliapp/src/containers/**/use*Reducer.js"
  - "src/main/cliapp/src/containers/**/use*SubResource*.js"
  - "src/main/cliapp/src/containers/**/useCopy*Source.js"
  - "src/main/cliapp/src/containers/**/useDuplicate*Source.js"
  - "src/main/cliapp/src/hooks/useDetailIdentifier.js"
  - "src/main/cliapp/src/hooks/useDetailFormReducer.js"
  - "src/main/cliapp/src/hooks/useEntitySubResource.js"
  - "src/main/cliapp/src/hooks/useSubResource*.js"
  - "src/main/cliapp/src/hooks/useSaveProgress.js"
  - "src/main/cliapp/src/utils/subResourceSet.js"
  - "src/main/cliapp/src/utils/slotAnnotations.js"
  - "src/main/cliapp/src/utils/processErrors.js"
  - "src/main/cliapp/src/components/SubResourcesContext.jsx"
  - "src/main/cliapp/src/components/SubResourceSaveButton.jsx"
  - "src/main/cliapp/src/components/SaveProgressOverlay.jsx"
  - "src/main/cliapp/src/components/synonyms/**"
  - "src/main/cliapp/src/components/secondaryIds/**"
  - "src/main/cliapp/src/components/relatedNotes/**"
  - "src/main/cliapp/src/components/crossReferences/**"
  - "src/main/cliapp/src/service/*SubResourceService.js"
---

# Detail and Create Pages

An entity with a detail page has three files in its page folder: `<Entity>DetailPage.jsx`, `<Entity>CreatePage.jsx` and `<Entity>Form.jsx`, which both pages render. Alleles, genes and constructs are the complete examples, with lists saved through their own endpoints and a save progress overlay. Constructs also show `useDetailFormReducer`. Copy the closest one instead of starting from scratch.

## Detail pages

- Read the identifier from the route with `useDetailIdentifier`, not with `useParams`. It puts back the part of an identifier that the browser split off at a `#`.
- Load the entity with `useQuery` and save it with `useMutation`, using `mutateAsync` when the page saves more than one thing in order.
- Hold the form in the entity's reducer, `use<Entity>Reducer`. Its standard actions are `SET` for a loaded or saved entity, `EDIT` for one field, and `SUBMIT` before a save. Newer reducers build on `useDetailFormReducer`.
- Put the API's field errors on the form with `processErrors` from `utils/processErrors.js`, and show the request's message in a toast with `errorMessageOf`.
- Show `DetailPageNotFound` when the entity doesn't exist, rather than an empty form.
- Use the shared page parts: `StickyHeader` with `DetailPageHeading`, `LoadingOverlay`, and `useFormFieldVisibility` with `FormFieldVisibilityMenu` for the fields a curator can hide.
- **Deprecate the entity as it was last saved, not as the form holds it.** Keep the saved copy in a ref when the query or a save returns, as `AlleleDetailPage` does, so unsaved edits aren't written with the deprecation.

## Create pages

- Render the same `<Entity>Form` as the detail page. Pass the difference between the two through the form's props, such as `mode` (`'detail'` or `'create'`), not by writing a second form.
- Offer Save & Close, Save & Add Another, Clear and Cancel, with one `handleSubmit(event, closeAfterSubmit)` behind both saves.
- Save the entity first, then its lists, with the new entity's id.
- **Keep the created entity in a ref.** When a list fails, the page stays open with the saved entity, and saving again must update that entity rather than create a second one.
- Save & Close opens the new entity's detail page with `navigate` and `encodeIdentifier(getDetailIdentifier(entity))`. Save & Add Another stays on the page and starts the next entity from a copy of the one just saved.
- Clear resets the reducer and every list.
- A page that can be opened to copy an existing entity loads it with its `useCopy<Entity>Source` hook (`useDuplicateCassetteSource` for cassettes).

## Lists saved through their own endpoint

Some of an entity's lists, such as an allele's cross references, aren't sent with the entity. Each has its own endpoint, `/<entity>/{id}/<list>`, and is read and saved as a whole list.

- Register each list in the page folder's `constants.js` (`ALLELE_SUB_RESOURCES`, `GENE_SUB_RESOURCES`, `CONSTRUCT_SUB_RESOURCES`) with its `path`, `label`, `errorField`, `prepare`, `strip` and `isSame`, plus what Save & Add Another needs to copy it. Optional `markUnsavableRows` and `unsavableRowsMessage` refuse rows that can't be saved as they are.
- Build the entry for a slot annotation list, such as synonyms or secondary IDs, with `slotAnnotationList` from `utils/slotAnnotations.js`.
- Read each list with `useEntitySubResource(entry, service, ownerId)`, where `service` is the entity's `SubResourceService` subclass, created once with `useMemo`. Gather them in `use<Entity>SubResources`, which returns them as `subResources`, spreads `subResourceSet` over them for `saveDirty`, `isDirty`, `resetAll` and `dirtySteps`, and adds `carryOverAll` for Save & Add Another.
- Give the lists to the form's sections through `SubResourcesProvider`. A section reads its list with `useSubResource(name)`, instead of the list passing through every component's props. It edits the rows with `useSubResourceRows` and `useSubResourceFormStrategy`.
- On a detail page (`mode === 'detail'`), a section can also save its list on its own with `SubResourceSaveButton`.
- Write the lists whether or not the entity saved, and report the entity's and each list's outcome together, so curators know what was saved.

## Showing a save that writes several things

- Use `useSaveProgress` with `SaveProgressOverlay`: `begin` with every step this save will write, `start` and `settle` each one as it runs, then `skipRemaining` and `finish` in a `finally`, so the overlay always closes.
- Wrap the page in `SaveProgressProvider` when sections have their own Save buttons, so they report to the same overlay.
- Wait for `finish()` to resolve `true` before leaving the page after a save.

## Behavior to watch for

- **Never write a list while it is loading or after its load failed.** The save replaces the stored rows, so it would delete them. Always save through the list's `save`, which refuses then, never by calling `replaceList` directly.
- The function options to `useSubResourceList` (`load`, `replace`, `prepare`, `strip`, `isSame`) must keep their identity across renders. Define them outside the component or in `useCallback`.
- The `entityTypes` passed to `useDetailFormReducer` must also keep its identity across renders.
- A list's errors come back keyed by row index under its `errorField`. `useSubResourceList` puts them on the right rows, so don't map them by hand.
