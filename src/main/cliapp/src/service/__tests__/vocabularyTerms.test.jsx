import { renderHook, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

const { find } = vi.hoisted(() => ({ find: vi.fn() }));
vi.mock('../SearchService', () => ({
	SearchService: class {
		find = find;
	},
}));

const { useVocabularyTermSetService } = await import('../useVocabularyTermSetService');
const { useControlledVocabularyService } = await import('../useControlledVocabularyService');

const namedTerms = (names) => names.map((name, index) => ({ id: index + 1, name }));

describe.each([
	['useVocabularyTermSetService', useVocabularyTermSetService, 'vocabularyTermSets.vocabularyLabel'],
	['useControlledVocabularyService', useControlledVocabularyService, 'vocabulary.vocabularyLabel'],
])('%s', (hookName, useTerms, labelField) => {
	beforeEach(() => find.mockReset());

	const loadTerms = async (names) => {
		find.mockResolvedValue({ results: namedTerms(names) });
		const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
		const wrapper = ({ children }) => <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
		const { result } = renderHook(() => useTerms('some_label'), { wrapper });
		expect(result.current).toBeUndefined();
		await waitFor(() => expect(result.current).toBeDefined());
		return result.current;
	};

	it('returns the terms sorted by name, ignoring case', async () => {
		const terms = await loadTerms([
			'gene_regulation_summary',
			'comment',
			'internal_note',
			'flanking_sequences',
			'deprecation_reason',
			'DNA_sequence',
			'gene_interaction_summary',
		]);

		expect(terms.map((term) => term.name)).toEqual([
			'comment',
			'deprecation_reason',
			'DNA_sequence',
			'flanking_sequences',
			'gene_interaction_summary',
			'gene_regulation_summary',
			'internal_note',
		]);
		expect(terms[2]).toEqual({ id: 6, name: 'DNA_sequence' });
	});

	it('asks for up to 100 terms with its label and returns every term it gets', async () => {
		const names = Array.from({ length: 40 }, (_, index) => `term_${String(index).padStart(2, '0')}`);
		const terms = await loadTerms(names.toReversed());

		expect(find).toHaveBeenCalledExactlyOnceWith('vocabularyterm', 100, 0, { [labelField]: 'some_label' });
		expect(terms.map((term) => term.name)).toEqual(names);
	});

	it('returns an empty list when no term has its label', async () => {
		expect(await loadTerms([])).toEqual([]);
	});
});
