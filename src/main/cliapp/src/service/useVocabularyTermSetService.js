import { useState, useEffect } from 'react';
import { useQuery } from '@tanstack/react-query';
import { SearchService } from './SearchService';
import { findSortedVocabularyTerms } from './vocabularyTerms';

/**
 * Loads a vocabulary term set's terms, for a dropdown to list.
 *
 * @param {string} vocabularyLabel - the term set's label, such as `gene_note_type`
 * @returns {Object[]|undefined} the terms sorted by name, ignoring case, or undefined until they have loaded
 */
export function useVocabularyTermSetService(vocabularyLabel) {
	const [terms, setTerms] = useState();
	const searchService = new SearchService();

	const { data, isSuccess } = useQuery({
		queryKey: ['terms', vocabularyLabel],
		queryFn: () => findSortedVocabularyTerms(searchService, { 'vocabularyTermSets.vocabularyLabel': vocabularyLabel }),
		placeholderData: (previousData) => previousData,
		refetchOnWindowFocus: false,
	});

	useEffect(() => {
		if (isSuccess && data) {
			setTerms(data);
		}
	}, [data, isSuccess]);

	return terms;
}
