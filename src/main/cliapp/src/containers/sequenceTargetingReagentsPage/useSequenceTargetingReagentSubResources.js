import { useMemo } from 'react';
import { SequenceTargetingReagentSubResourceService } from '../../service/SequenceTargetingReagentSubResourceService';
import { useEntitySubResource } from '../../hooks/useEntitySubResource';
import { subResourceSet } from '../../utils/subResourceSet';
import { STR_SUB_RESOURCES } from './constants';

/**
 * Every list in {@link STR_SUB_RESOURCES} for one STR, for a page that saves, resets and tracks them together.
 *
 * @param {number} [strId] the STR to read on load. Create passes none and saves once it has one.
 * @returns {{subResources: Object, saveDirty: Function, isDirty: boolean, isSaving: boolean, resetAll: Function,
 *   dirtySteps: Array<{key: string, label: string}>}} the lists keyed as sections read them, a save of the edited
 *   ones, whether any is edited or being written, a reset of them all, and the edited lists as save progress rows
 */
export const useSequenceTargetingReagentSubResources = (strId) => {
	const subResourceService = useMemo(() => new SequenceTargetingReagentSubResourceService(), []);
	const synonyms = useEntitySubResource(STR_SUB_RESOURCES.synonyms, subResourceService, strId);
	const secondaryIdentifiers = useEntitySubResource(STR_SUB_RESOURCES.secondaryIdentifiers, subResourceService, strId);
	const crossReferences = useEntitySubResource(STR_SUB_RESOURCES.crossReferences, subResourceService, strId);
	const sequenceTargetingReagentGeneAssociations = useEntitySubResource(
		STR_SUB_RESOURCES.sequenceTargetingReagentGeneAssociations,
		subResourceService,
		strId
	);
	const relatedNotes = useEntitySubResource(STR_SUB_RESOURCES.relatedNotes, subResourceService, strId);
	const references = useEntitySubResource(STR_SUB_RESOURCES.references, subResourceService, strId);

	const subResources = {
		synonyms,
		secondaryIdentifiers,
		crossReferences,
		sequenceTargetingReagentGeneAssociations,
		relatedNotes,
		references,
	};

	return { subResources, ...subResourceSet(subResources) };
};
