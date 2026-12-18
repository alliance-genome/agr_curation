import { useMemo } from 'react';
import { AgmSubResourceService } from '../../service/AgmSubResourceService';
import { useEntitySubResource } from '../../hooks/useEntitySubResource';
import { subResourceSet } from '../../utils/subResourceSet';
import { AGM_SUB_RESOURCES } from './constants';

/**
 * Every list in {@link AGM_SUB_RESOURCES} for one AGM, for a page that saves, resets and tracks them together.
 *
 * @param {number} [agmId] the AGM to read on load. Create passes none and saves once it has one.
 * @returns {{subResources: Object, saveDirty: Function, isDirty: boolean, isSaving: boolean, resetAll: Function,
 *   carryOverAll: Function, dirtySteps: Array<{key: string, label: string}>}} the lists keyed as sections read them,
 *   a save of the edited ones, whether any is edited or being written, a reset of them all, a start over of them all
 *   from copies of their rows, and the edited lists as save progress rows
 */
export const useAgmSubResources = (agmId) => {
	const subResourceService = useMemo(() => new AgmSubResourceService(), []);
	const agmSynonyms = useEntitySubResource(AGM_SUB_RESOURCES.agmSynonyms, subResourceService, agmId);
	const agmSecondaryIds = useEntitySubResource(AGM_SUB_RESOURCES.agmSecondaryIds, subResourceService, agmId);
	const agmSequenceTargetingReagentAssociations = useEntitySubResource(
		AGM_SUB_RESOURCES.agmSequenceTargetingReagentAssociations,
		subResourceService,
		agmId
	);

	const subResources = { agmSynonyms, agmSecondaryIds, agmSequenceTargetingReagentAssociations };

	/**
	 * Starts every list over with copies of the rows it shows, for the next AGM to be created from the last one's
	 * rows. A list that is not copied, or whose section is hidden, starts over empty, so nothing the curator cannot
	 * see is saved.
	 *
	 * @param {(fieldName: string) => boolean} isVisible whether the form shows a field's section
	 */
	const carryOverAll = (isVisible) =>
		Object.entries(subResources).forEach(([type, subResource]) => {
			const { buildCopies, section } = AGM_SUB_RESOURCES[type];
			subResource.startOver(buildCopies && isVisible(section) ? buildCopies(subResource.rows) : []);
		});

	return { subResources, ...subResourceSet(subResources), carryOverAll };
};
