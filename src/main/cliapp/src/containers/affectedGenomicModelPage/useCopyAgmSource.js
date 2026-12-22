import { useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { AffectedGenomicModelService } from '../../service/AffectedGenomicModelService';
import { AgmSubResourceService } from '../../service/AgmSubResourceService';
import { capitalize, getIdentifier } from '../../utils/utils';
import { AGM_SUB_RESOURCES } from './constants';
import { buildAgmCopy } from './utils';

/**
 * Fills the AGM create form with a copy of the AGM named by the `from` search parameter, which the Clone buttons and
 * the table's copy action set. Loads that AGM from the API and sets the form from it, then loads each of its lists
 * that is copied, through the list's sub-resource, and sets copies of the rows on the form; a list whose section is
 * hidden is left empty. The form is filled once per page load, so a clear afterwards starts blank. An AGM or list
 * that cannot be loaded is reported in a toast.
 *
 * @param {Object} params
 * @param {Function} params.agmDispatch - the create form's reducer dispatch
 * @param {Object} params.subResources - the create form's lists, keyed as in {@link AGM_SUB_RESOURCES}
 * @param {(fieldName: string) => boolean} params.isVisible - whether the form shows a field's section
 * @param {Object} params.toastError - ref to the toast that reports a source that cannot be loaded
 * @returns {{ isLoading: boolean }} true while the source AGM or any of its lists load
 */
export const useCopyAgmSource = ({ agmDispatch, subResources, isVisible, toastError }) => {
	const [searchParams] = useSearchParams();
	const sourceIdentifier = searchParams.get('from');
	const agmService = useMemo(() => new AffectedGenomicModelService(), []);
	const subResourceService = useMemo(() => new AgmSubResourceService(), []);

	const {
		isFetching: sourceAgmIsLoading,
		data: sourceAgmData,
		isError: sourceAgmLoadFailed,
	} = useQuery({
		queryKey: ['agmCopySource', sourceIdentifier],
		queryFn: () => agmService.getAGM(sourceIdentifier),
		enabled: Boolean(sourceIdentifier),
		staleTime: Infinity,
		retry: false,
		refetchOnWindowFocus: false,
		refetchOnReconnect: false,
	});

	const sourceAgmApplied = useRef(false);
	const [listsLoading, setListsLoading] = useState(0);
	// The form's setters and section visibility as of the latest render, read when the source arrives.
	const formState = useRef({ subResources, isVisible });
	useEffect(() => {
		formState.current = { subResources, isVisible };
	});

	useEffect(() => {
		if (!sourceIdentifier || sourceAgmApplied.current) return;
		if (!sourceAgmData && !sourceAgmLoadFailed) return;

		sourceAgmApplied.current = true;
		const sourceAgm = sourceAgmData?.data?.entity;
		if (!sourceAgm) {
			toastError.current?.show({
				life: 7000,
				severity: 'error',
				summary: 'Page error: ',
				detail: `Could not load AGM ${sourceIdentifier} to clone`,
				sticky: false,
			});
			return;
		}

		agmDispatch({ type: 'SET', value: buildAgmCopy(sourceAgm) });

		Object.entries(AGM_SUB_RESOURCES).forEach(async ([type, { path, label, buildCopies, section }]) => {
			if (!buildCopies || !formState.current.isVisible(section)) return;

			setListsLoading((count) => count + 1);
			try {
				const response = await subResourceService.getList(sourceAgm.id, path);
				const copies = await buildCopies(response?.data?.entities ?? []);
				if (copies.length > 0) formState.current.subResources[type].setRows(copies);
			} catch (error) {
				console.warn(`Could not load ${label} for AGM ${sourceAgm.id}`, error);
				toastError.current?.show({
					life: 7000,
					severity: 'warn',
					summary: `${capitalize(label)} not copied: `,
					detail: `Could not load the ${label} of AGM ${getIdentifier(sourceAgm)}`,
					sticky: false,
				});
			} finally {
				setListsLoading((count) => count - 1);
			}
		});
	}, [sourceIdentifier, sourceAgmData, sourceAgmLoadFailed, agmDispatch, subResourceService, toastError]);

	return { isLoading: sourceAgmIsLoading || listsLoading > 0 };
};
