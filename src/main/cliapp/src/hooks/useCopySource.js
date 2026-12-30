import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { capitalize, errorMessageOf } from '../utils/utils';

/**
 * Fills a create form with a copy of the entity named by the `from` search parameter. Loads that entity from the API
 * and sets the form from it, then loads each of its lists through the list's sub-resource and sets copies of the rows
 * on the form. Lists whose section is hidden are left empty, so nothing is copied until the curator's saved field
 * visibility is known. The form is filled once per page load, so a clear afterwards starts blank. An entity or list
 * that cannot be loaded is reported in a toast.
 *
 * @param {Object} params
 * @param {string} params.entityLabel - what the messages call the entity, such as "STR"
 * @param {(identifier: string) => Promise<Object>} params.loadEntity - requests the entity
 * @param {(entityId: number, path: string) => Promise<Object>} params.loadList - requests one of its lists
 * @param {Object} params.listEntries - the page's sub-resource entries, each with `path`, `label`, `section` and
 *   `buildCopies`, which turns the rows the entity holds into rows for a new one
 * @param {(entity: Object, isVisible: (fieldName: string) => boolean) => Object} params.buildCopy - the new entity
 *   the form starts from
 * @param {Function} params.dispatch - the create form's reducer dispatch
 * @param {Object} params.subResources - the create form's lists, keyed as in `listEntries`
 * @param {{isVisible: (fieldName: string) => boolean, isLoaded: boolean}} params.fieldVisibility - what the form
 *   shows, from `useFormFieldVisibility`
 * @param {Object} params.toastError - ref to the toast that reports what cannot be loaded
 * @returns {{ isLoading: boolean }} true until the source entity and its lists are copied or have failed to load
 */
export const useCopySource = (params) => {
	const { entityLabel, loadEntity, fieldVisibility } = params;
	const [searchParams] = useSearchParams();
	const sourceIdentifier = searchParams.get('from');

	const { data: sourceData, error: sourceError } = useQuery({
		queryKey: ['copySource', entityLabel, sourceIdentifier],
		queryFn: () => loadEntity(sourceIdentifier),
		enabled: Boolean(sourceIdentifier),
		staleTime: Infinity,
		retry: false,
		refetchOnWindowFocus: false,
		refetchOnReconnect: false,
	});

	const sourceApplied = useRef(false);
	const [entityIsLoading, setEntityIsLoading] = useState(Boolean(sourceIdentifier));
	const [listsLoading, setListsLoading] = useState(0);
	// The form's setters and section visibility as of the latest render, read when the source arrives.
	const latestParams = useRef(params);
	useEffect(() => {
		latestParams.current = params;
	});

	useEffect(() => {
		if (!sourceIdentifier || sourceApplied.current) return;
		if (!fieldVisibility.isLoaded || (!sourceData && !sourceError)) return;

		sourceApplied.current = true;
		setEntityIsLoading(false);
		const { loadList, listEntries, buildCopy, dispatch, toastError } = latestParams.current;
		const { isVisible } = latestParams.current.fieldVisibility;
		const showProblem = (severity, summary, detail) =>
			toastError.current?.show({ life: 10000, severity, summary, detail, sticky: false });

		const source = sourceData?.data?.entity;
		if (!source) {
			const reason = sourceError ? errorMessageOf(sourceError) : `No ${entityLabel} has this identifier`;
			showProblem('error', `${entityLabel} ${sourceIdentifier} not copied: `, reason);
			return;
		}

		dispatch({ type: 'SET', value: buildCopy(source, isVisible) });

		Object.entries(listEntries).forEach(async ([type, { path, label, buildCopies, section }]) => {
			if (!isVisible(section)) return;

			setListsLoading((count) => count + 1);
			try {
				const response = await loadList(source.id, path);
				const copies = await buildCopies(response?.data?.entities ?? []);
				latestParams.current.subResources[type].startOver(copies);
			} catch (error) {
				showProblem('warn', `${capitalize(label)} not copied: `, errorMessageOf(error));
			} finally {
				setListsLoading((count) => count - 1);
			}
		});
	}, [entityLabel, sourceIdentifier, sourceData, sourceError, fieldVisibility.isLoaded]);

	return { isLoading: entityIsLoading || listsLoading > 0 };
};
