import { useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { SequenceTargetingReagentService } from '../../service/SequenceTargetingReagentService';
import { SequenceTargetingReagentSubResourceService } from '../../service/SequenceTargetingReagentSubResourceService';
import { capitalize, errorMessageOf } from '../../utils/utils';
import { STR_SUB_RESOURCES } from './constants';
import { buildStrCopy } from './utils';

/**
 * Fills the STR create form with a copy of the STR named by the `from` search parameter, which the Clone button and
 * the table's clone action set. Loads that STR from the API and sets the form from it, then loads each of its lists
 * through the list's sub-resource and sets copies of the rows on the form. Fields and lists whose section is hidden
 * are left empty. The form is filled once per page load, so a clear afterwards starts blank. An STR or list that
 * cannot be loaded is reported in a toast.
 *
 * @param {Object} params
 * @param {Function} params.strDispatch - the create form's reducer dispatch
 * @param {Object} params.subResources - the create form's lists, keyed as in {@link STR_SUB_RESOURCES}
 * @param {(fieldName: string) => boolean} params.isVisible - whether the form shows a field's section
 * @param {Object} params.toastError - ref to the toast that reports what cannot be loaded
 * @returns {{ isLoading: boolean }} true while the source STR or any of its lists load
 */
export const useCopyStrSource = ({ strDispatch, subResources, isVisible, toastError }) => {
	const [searchParams] = useSearchParams();
	const sourceIdentifier = searchParams.get('from');
	const strService = useMemo(() => new SequenceTargetingReagentService(), []);
	const subResourceService = useMemo(() => new SequenceTargetingReagentSubResourceService(), []);

	const {
		isFetching: sourceStrIsLoading,
		data: sourceStrData,
		error: sourceStrError,
	} = useQuery({
		queryKey: ['strCopySource', sourceIdentifier],
		queryFn: () => strService.getSequenceTargetingReagent(sourceIdentifier),
		enabled: Boolean(sourceIdentifier),
		staleTime: Infinity,
		retry: false,
		refetchOnWindowFocus: false,
		refetchOnReconnect: false,
	});

	const sourceStrApplied = useRef(false);
	const [listsLoading, setListsLoading] = useState(0);
	// The form's setters and section visibility as of the latest render, read when the source arrives.
	const formState = useRef({ subResources, isVisible });
	useEffect(() => {
		formState.current = { subResources, isVisible };
	});

	useEffect(() => {
		if (!sourceIdentifier || sourceStrApplied.current) return;
		if (!sourceStrData && !sourceStrError) return;

		sourceStrApplied.current = true;
		const showProblem = (severity, summary, detail) =>
			toastError.current?.show({ life: 10000, severity, summary, detail, sticky: false });

		const sourceStr = sourceStrData?.data?.entity;
		if (!sourceStr) {
			const reason = sourceStrError ? errorMessageOf(sourceStrError) : 'No STR has this identifier';
			showProblem('error', `STR ${sourceIdentifier} not copied: `, reason);
			return;
		}

		strDispatch({ type: 'SET', value: buildStrCopy(sourceStr, formState.current.isVisible) });

		Object.entries(STR_SUB_RESOURCES).forEach(async ([type, { path, label, buildCopies, section }]) => {
			if (!formState.current.isVisible(section)) return;

			setListsLoading((count) => count + 1);
			try {
				const response = await subResourceService.getList(sourceStr.id, path);
				const copies = await buildCopies(response?.data?.entities ?? []);
				formState.current.subResources[type].startOver(copies);
			} catch (error) {
				showProblem('warn', `${capitalize(label)} not copied: `, errorMessageOf(error));
			} finally {
				setListsLoading((count) => count - 1);
			}
		});
	}, [sourceIdentifier, sourceStrData, sourceStrError, strDispatch, subResourceService, toastError]);

	return { isLoading: sourceStrIsLoading || listsLoading > 0 };
};
