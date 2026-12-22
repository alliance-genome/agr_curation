import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { screen } from '@testing-library/react';
import { renderWithClient } from '../../tools/jest/utils';

const errorMessage = "SearchException: HSEARCH000610: Unknown field 'crossReferences.foo'.";

// msw cannot intercept this app's fetch based ApiClient, so stub the search directly.
vi.mock('../SearchService', () => ({
	SearchService: class {
		search = vi.fn(() =>
			Promise.reject({ response: { status: 500, statusText: 'Internal Server Error', data: { errorMessage } } })
		);
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

vi.mock('../useVocabularyTermSetService');
vi.mock('../useControlledVocabularyService');

const { PhenotypeAnnotationsTable } = await import(
	'../../containers/phenotypeAnnotationsPage/PhenotypeAnnotationsTable'
);
const { GeneExpressionAnnotationsTable } = await import(
	'../../containers/geneExpressionAnnotationsPage/GeneExpressionAnnotationsTable'
);
const { GeneGeneticInteractionsTable } = await import(
	'../../containers/geneGeneticInteractionsPage/GeneGeneticInteractionsTable'
);
const { GeneMolecularInteractionsTable } = await import(
	'../../containers/geneMolecularInteractionsPage/GeneMolecularInteractionsTable'
);
const { AgmAlleleAssociationsTable } = await import(
	'../../containers/agmAlleleAssociationsPage/AgmAlleleAssociationsTable'
);
const { AlleleGeneAssociationsTable } = await import(
	'../../containers/alleleGeneAssociationsPage/AlleleGeneAssociationsTable'
);

describe('Search error toast on the read-only tables', () => {
	beforeEach(() => window.localStorage.clear());

	it.each([
		['PhenotypeAnnotationsTable', PhenotypeAnnotationsTable],
		['GeneExpressionAnnotationsTable', GeneExpressionAnnotationsTable],
		['GeneGeneticInteractionsTable', GeneGeneticInteractionsTable],
		['GeneMolecularInteractionsTable', GeneMolecularInteractionsTable],
		['AgmAlleleAssociationsTable', AgmAlleleAssociationsTable],
		['AlleleGeneAssociationsTable', AlleleGeneAssociationsTable],
	])('%s shows the server error message when the search fails', async (_name, Table) => {
		renderWithClient(
			<BrowserRouter>
				<Table />
			</BrowserRouter>
		);

		expect(await screen.findByText(errorMessage, {}, { timeout: 5000 })).toBeInTheDocument();
		expect(screen.getByText('Search error')).toBeInTheDocument();
	});
});
