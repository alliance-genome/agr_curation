import { addDataKey, sortedCuries } from '../../utils/rows';

export const generateCrossRefSearchField = (reference) => {
	const { crossReferences, curieField } = getCrossReferences(reference);

	// The API leaves an empty list out, so a reference without cross references arrives without the key
	let refStrings = (crossReferences ?? []).map((crossRef) => crossRef[curieField]);

	return refStrings.join();
};

export const getCrossReferences = (reference) => {
	let crossReferences;
	let curieField;

	if (reference.cross_references) {
		crossReferences = structuredClone(reference.cross_references);
		curieField = 'curie';
	} else if (reference.crossReferences) {
		crossReferences = structuredClone(reference.crossReferences);
		curieField = 'referencedCurie';
	} else {
		return {};
	}

	return { crossReferences, curieField };
};

export const getShortCitation = (reference) => {
	let shortCitation;
	if (!reference.short_citation && !reference.shortCitation) return;

	if (reference.short_citation) {
		shortCitation = reference.short_citation;
	} else if (reference.shortCitation) {
		shortCitation = reference.shortCitation;
	}

	return shortCitation;
};

/**
 * Readies references for the references table: each gets its own `dataKey`, the cross reference
 * curies its filter matches on, and a `shortCitation` whichever shape it arrived in.
 *
 * @param {Object[]} references references as the API or the reference search returns them, or as the table
 *   holds them
 * @returns {Object[]} copies ready for the table; the argument is not modified
 */
export const prepareReferences = (references) =>
	(references ?? []).map((reference) => {
		const row = {
			...reference,
			shortCitation: getShortCitation(reference),
			crossReferencesFilter: generateCrossRefSearchField(reference),
		};
		addDataKey(row);
		return row;
	});

/**
 * A reference as the references sub-resource takes it, which reads only the curie.
 *
 * @param {Object} reference
 * @returns {{ type: string, curie: string }}
 */
export const stripReference = (reference) => ({ type: 'Reference', curie: reference.curie });

/**
 * Whether two lists hold the same references, by curie and in any order.
 *
 * @param {Object[]} references
 * @param {Object[]} otherReferences
 * @returns {boolean}
 */
export const haveSameReferences = (references, otherReferences) => {
	if (references.length !== otherReferences.length) return false;

	const otherCuries = sortedCuries(otherReferences);
	return sortedCuries(references).every((curie, index) => curie === otherCuries[index]);
};
