import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {
	getCellByHeader,
	pickSuggestionInColumn,
	selectInColumn,
	typeInColumn,
} from '../../allelesPage/__tests__/alleleFormTestUtils';
import { PAGE_LOAD_WAIT, renderAtStrRoute, section, storedStr } from './strDetailTestUtils';

const { getSequenceTargetingReagent, saveSequenceTargetingReagentDetail, getRows, replaceRows } = vi.hoisted(() => ({
	getSequenceTargetingReagent: vi.fn(),
	saveSequenceTargetingReagentDetail: vi.fn(),
	getRows: vi.fn(),
	replaceRows: vi.fn(),
}));

vi.mock('../../../service/SequenceTargetingReagentService', async () =>
	(await import('./strDetailTestUtils')).mockStrService({
		getSequenceTargetingReagent,
		saveSequenceTargetingReagentDetail,
	})
);
vi.mock('../../../service/SequenceTargetingReagentSubResourceService', async () =>
	(await import('./strDetailTestUtils')).mockStrSubResourceService({ getRows, replaceRows })
);
// The gene autosuggest finds pax6b for any query.
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() =>
			Promise.resolve({
				results: [
					{
						type: 'Gene',
						id: 32,
						primaryExternalId: 'ZFIN:ZDB-GENE-2',
						geneSymbol: { displayText: 'pax6b', formatText: 'pax6b' },
					},
				],
				totalResults: 1,
			})
		);
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));
vi.mock('../../../service/ResourceDescriptorService', async () =>
	(await import('../../genesPage/__tests__/geneServiceMocks')).mockResourceDescriptorService()
);
vi.mock('../../../service/useControlledVocabularyService');
vi.mock('../../../service/useVocabularyTermSetService');

const { termSetTermsFor } = await import('../../../service/__mocks__/useVocabularyTermSetService');
const SequenceTargetingReagentDetailPage = (await import('../SequenceTargetingReagentDetailPage')).default;

const GENE_FIELD = 'sequenceTargetingReagentGeneAssociationObject';
const [TARGETS, OTHER_RELATION] = termSetTermsFor('str_gene_relation');
const PAX6A = {
	type: 'Gene',
	id: 31,
	primaryExternalId: 'ZFIN:ZDB-GENE-1',
	geneSymbol: { displayText: 'pax6a', formatText: 'pax6a' },
};
const EVIDENCE = {
	type: 'Reference',
	id: 51,
	curie: 'AGRKB:101000000000001',
	crossReferences: [{ referencedCurie: 'PMID:1' }],
};

const storedAssociations = [
	{
		id: 11,
		relation: TARGETS,
		[GENE_FIELD]: PAX6A,
		evidence: [EVIDENCE],
		internal: false,
		obsolete: false,
		createdBy: { uniqueId: 'ZFIN:CURATOR' },
	},
];
const STORED_LISTS = {
	synonyms: ['MO1-pax6', 'pax6a-MO1'],
	secondaryids: ['ZFIN:ZDB-MRPHLNO-1'],
	geneassociations: storedAssociations,
};

const bodyRows = (name) => section(name).querySelectorAll('tbody tr');
const geneInputValue = (rowIndex) =>
	getCellByHeader(section('Targeted Genes'), 'Targeted Gene', rowIndex).querySelector('input').value;

const renderLoaded = async () => {
	renderAtStrRoute(<SequenceTargetingReagentDetailPage />);
	await waitFor(() => expect(bodyRows('Synonyms')).toHaveLength(2), PAGE_LOAD_WAIT);
	await waitFor(() => expect(bodyRows('Targeted Genes')).toHaveLength(1), PAGE_LOAD_WAIT);
	// Lets the rows' editors settle before they are clicked.
	await act(async () => {
		await new Promise((resolve) => setTimeout(resolve, 0));
	});
};

describe('<SequenceTargetingReagentDetailPage /> lists', { timeout: 30000 }, () => {
	beforeEach(() => {
		window.localStorage.removeItem('SequenceTargetingReagentDetailFormSettings');
		[getSequenceTargetingReagent, saveSequenceTargetingReagentDetail, getRows, replaceRows].forEach((stub) =>
			stub.mockReset()
		);
		getSequenceTargetingReagent.mockResolvedValue({ data: { entity: storedStr } });
		saveSequenceTargetingReagentDetail.mockImplementation((str) => Promise.resolve({ data: { entity: str } }));
		getRows.mockImplementation((path) => Promise.resolve({ data: { entities: STORED_LISTS[path] ?? [] } }));
		replaceRows.mockImplementation((path, strId, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	it("reads each of the STR's lists by its id and shows them, with nothing pending", async () => {
		await renderLoaded();

		['synonyms', 'secondaryids', 'crossreferences', 'geneassociations', 'relatednotes', 'references'].forEach((path) =>
			expect(getRows).toHaveBeenCalledWith(path, storedStr.id)
		);
		expect(getCellByHeader(section('Synonyms'), 'Synonym', 1).querySelector('input').value).toBe('pax6a-MO1');
		expect(geneInputValue(0)).toBe('pax6a (ZFIN:ZDB-GENE-1)');
		expect(getCellByHeader(section('Targeted Genes'), 'Created By', 0).textContent).toBe('ZFIN:CURATOR');
		expect(screen.getByRole('button', { name: 'Save' })).toBeDisabled();
		expect(screen.queryByText('Pending Edits!')).not.toBeInTheDocument();
	});

	it("saves the synonyms alone with their section's Save, as plain strings", async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.click(bodyRows('Synonyms')[0].querySelector('.pi-trash').closest('button'));
		expect(within(section('Synonyms')).getByText('Pending Edits!')).toBeInTheDocument();
		await user.click(screen.getByRole('button', { name: 'Save Synonyms' }));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledWith('synonyms', storedStr.id, ['pax6a-MO1']));
		expect(replaceRows).toHaveBeenCalledTimes(1);
		expect(saveSequenceTargetingReagentDetail).not.toHaveBeenCalled();
		await waitFor(() => expect(within(section('Synonyms')).queryByText('Pending Edits!')).not.toBeInTheDocument());
	});

	it('writes the STR and then each edited list from the page Save, showing the progress of each', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.click(bodyRows('Synonyms')[0].querySelector('.pi-trash').closest('button'));
		selectInColumn(section('Targeted Genes'), 'Relation', OTHER_RELATION.name, 0);
		fireEvent.click(screen.getByRole('button', { name: 'Save' }));

		const progress = screen.getByRole('status', { name: 'Save progress' });
		expect(
			within(progress)
				.getAllByRole('listitem')
				.map((item) => item.textContent.split(':')[0])
		).toEqual(['STR', 'Synonyms', 'Targeted genes']);
		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2));
		expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1);
		const [path, strId, rows] = replaceRows.mock.calls[1];
		expect([path, strId]).toEqual(['geneassociations', storedStr.id]);
		expect(rows).toEqual([{ ...storedAssociations[0], relation: OTHER_RELATION }]);
		expect(await screen.findByText('STR Saved')).toBeInTheDocument();
	});

	it('keeps a list the API rejects pending with its row errors, while the others save', async () => {
		const user = userEvent.setup();
		replaceRows.mockImplementation((path, strId, rows) =>
			path === 'geneassociations'
				? Promise.reject({
						response: {
							status: 400,
							data: {
								errorMessage: `Could not update Targeted Genes for: [${storedStr.id}]`,
								supplementalData: {
									errorMap: { sequenceTargetingReagentGeneAssociations: { 0: { relation: 'Not a valid entry' } } },
								},
							},
						},
					})
				: Promise.resolve({ data: { entities: rows } })
		);
		await renderLoaded();

		await user.click(bodyRows('Synonyms')[0].querySelector('.pi-trash').closest('button'));
		selectInColumn(section('Targeted Genes'), 'Relation', OTHER_RELATION.name, 0);
		await user.click(screen.getByRole('button', { name: 'Save' }));

		await waitFor(() =>
			expect(getCellByHeader(section('Targeted Genes'), 'Relation', 0).textContent).toContain('Not a valid entry')
		);
		expect(within(section('Targeted Genes')).getByText('Pending Edits!')).toBeInTheDocument();
		expect(within(section('Synonyms')).queryByText('Pending Edits!')).not.toBeInTheDocument();
		expect(await screen.findByText(/Targeted genes not saved/)).toBeInTheDocument();
	});

	it('adds a targeted gene picked from the autosuggest, with its relation', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.click(screen.getByRole('button', { name: 'Add Targeted Gene' }));
		await waitFor(() => expect(bodyRows('Targeted Genes')).toHaveLength(2));
		selectInColumn(section('Targeted Genes'), 'Relation', TARGETS.name, 0);
		await pickSuggestionInColumn(section('Targeted Genes'), 'Targeted Gene', 'pax6b', /pax6b/, 0);
		await user.click(screen.getByRole('button', { name: 'Save Targeted Genes' }));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(1));
		const [, , rows] = replaceRows.mock.calls[0];
		expect(rows[0]).toEqual({
			relation: TARGETS,
			[GENE_FIELD]: expect.objectContaining({ id: 32 }),
			evidence: [],
			internal: false,
			obsolete: false,
		});
		expect(rows[1]).toEqual(storedAssociations[0]);
	});

	it('refuses to save a targeted gene that is only typed, marking it', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.click(screen.getByRole('button', { name: 'Add Targeted Gene' }));
		await waitFor(() => expect(bodyRows('Targeted Genes')).toHaveLength(2));
		typeInColumn(section('Targeted Genes'), 'Targeted Gene', 'typed-gene', 0);
		await user.click(screen.getByRole('button', { name: 'Save Targeted Genes' }));

		await waitFor(() =>
			expect(getCellByHeader(section('Targeted Genes'), 'Targeted Gene', 0).textContent).toContain(
				'Select from the autosuggest'
			)
		);
		expect(replaceRows).not.toHaveBeenCalled();
	});
});
