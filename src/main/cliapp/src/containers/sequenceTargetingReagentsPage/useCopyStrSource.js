import { useMemo } from 'react';
import { SequenceTargetingReagentService } from '../../service/SequenceTargetingReagentService';
import { SequenceTargetingReagentSubResourceService } from '../../service/SequenceTargetingReagentSubResourceService';
import { useCopySource } from '../../hooks/useCopySource';
import { STR_SUB_RESOURCES } from './constants';
import { buildStrCopy } from './utils';

/**
 * Fills the STR create form with a copy of the STR named by the `from` search parameter, which the Clone button and
 * the table's clone action set. Copies its fields and lists as `useCopySource` describes.
 *
 * @param {Object} params
 * @param {Function} params.strDispatch - the create form's reducer dispatch
 * @param {Object} params.subResources - the create form's lists, keyed as in {@link STR_SUB_RESOURCES}
 * @param {{isVisible: (fieldName: string) => boolean, isLoaded: boolean}} params.fieldVisibility - what the form
 *   shows, from `useFormFieldVisibility`
 * @param {Object} params.toastError - ref to the toast that reports what cannot be loaded
 * @returns {{ isLoading: boolean }} true until the STR and its lists are copied or have failed to load
 */
export const useCopyStrSource = ({ strDispatch, subResources, fieldVisibility, toastError }) => {
	const strService = useMemo(() => new SequenceTargetingReagentService(), []);
	const subResourceService = useMemo(() => new SequenceTargetingReagentSubResourceService(), []);

	return useCopySource({
		entityLabel: 'STR',
		loadEntity: (identifier) => strService.getSequenceTargetingReagent(identifier),
		loadList: (strId, path) => subResourceService.getList(strId, path),
		listEntries: STR_SUB_RESOURCES,
		buildCopy: buildStrCopy,
		dispatch: strDispatch,
		subResources,
		fieldVisibility,
		toastError,
	});
};
