import { Endpoints } from '../constants/Endpoints';

const TERM_LIMIT = 100;

/**
 * Finds vocabulary terms and sorts them by name, ignoring case, for a dropdown to list. Returns at most 100 terms.
 *
 * @param {import('./SearchService').SearchService} searchService
 * @param {Object} findParams - the fields the terms must match, such as `{ 'vocabulary.vocabularyLabel': 'name_type' }`
 * @returns {Promise<Object[]>} the terms
 */
export const findSortedVocabularyTerms = async (searchService, findParams) => {
	const { results } = await searchService.find(Endpoints.Vocabulary.TERM, TERM_LIMIT, 0, findParams);
	return (results ?? []).toSorted((termA, termB) =>
		termA.name.localeCompare(termB.name, 'en', { sensitivity: 'base' })
	);
};
