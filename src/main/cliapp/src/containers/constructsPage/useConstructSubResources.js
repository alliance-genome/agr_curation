import { useMemo } from 'react';
import { ConstructSubResourceService } from '../../service/ConstructSubResourceService';
import { useEntitySubResource } from '../../hooks/useEntitySubResource';
import { subResourceSet } from '../../utils/subResourceSet';
import { CONSTRUCT_SUB_RESOURCES } from './constants';

/**
 * Every list in {@link CONSTRUCT_SUB_RESOURCES} for one construct, for a page that saves, resets and tracks them
 * together.
 *
 * @param {number} [constructId] the construct to read on load. Create passes none and saves once it has one.
 * @returns {{subResources: Object, saveDirty: Function, isDirty: boolean, isSaving: boolean, resetAll: Function,
 *   carryOverAll: Function, dirtySteps: Array<{key: string, label: string}>}} the lists keyed as sections read them,
 *   a save of the edited ones, whether any is edited or being written, a reset of them all, a start over of them all
 *   from copies of their rows, and the edited lists as save progress rows
 */
export const useConstructSubResources = (constructId) => {
	const subResourceService = useMemo(() => new ConstructSubResourceService(), []);
	const constructSynonyms = useEntitySubResource(
		CONSTRUCT_SUB_RESOURCES.constructSynonyms,
		subResourceService,
		constructId
	);
	const secondaryIdentifiers = useEntitySubResource(
		CONSTRUCT_SUB_RESOURCES.secondaryIdentifiers,
		subResourceService,
		constructId
	);
	const constructCassetteAssociations = useEntitySubResource(
		CONSTRUCT_SUB_RESOURCES.constructCassetteAssociations,
		subResourceService,
		constructId
	);
	const relatedNotes = useEntitySubResource(CONSTRUCT_SUB_RESOURCES.relatedNotes, subResourceService, constructId);
	const references = useEntitySubResource(CONSTRUCT_SUB_RESOURCES.references, subResourceService, constructId);

	const subResources = {
		constructSynonyms,
		secondaryIdentifiers,
		constructCassetteAssociations,
		relatedNotes,
		references,
	};

	/**
	 * Starts every list over with copies of the rows it shows, for the next construct to be created from the last
	 * one's rows. A list whose section is hidden starts over empty, so nothing the curator cannot see is saved.
	 *
	 * @param {(fieldName: string) => boolean} isVisible whether the form shows a field's section
	 */
	const carryOverAll = (isVisible) =>
		Object.entries(subResources).forEach(([type, subResource]) => {
			const { buildCopies, section } = CONSTRUCT_SUB_RESOURCES[type];
			subResource.startOver(isVisible(section) ? buildCopies(subResource.rows) : []);
		});

	return { subResources, ...subResourceSet(subResources), carryOverAll };
};
