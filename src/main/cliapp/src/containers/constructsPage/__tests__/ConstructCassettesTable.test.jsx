import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';

const { search } = vi.hoisted(() => ({ search: vi.fn() }));

vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = search;
	},
}));

const { ConstructCassettesTable } = await import('../cassettes/ConstructCassettesTable');

const STORED_CASSETTE = {
	id: 200133829,
	primaryExternalId: 'FB:FBal0220761',
	uniqueId: 'FB:FBal0220761',
	placeholder: false,
	dataProvider: { abbreviation: 'FB' },
	cassetteSymbol: { displayText: 'croc[JF02416]' },
	cassetteSynonyms: [{ displayText: 'cassette synonym 1' }],
	cassetteComponents: [{ componentSymbol: 'UAS', relation: { name: 'is_regulated_by' } }],
};

const ASSOCIATIONS = [
	{
		id: 3,
		relation: { name: 'has_transcriptional_unit' },
		evidence: [{ curie: 'AGRKB:101000000000001', primaryCrossReferenceCurie: 'PMID:1' }],
		relatedNotes: [{ freeText: 'a note', noteType: { name: 'summary' } }],
		updatedBy: { uniqueId: 'FB:curator' },
		constructCassetteAssociationObject: { id: 200133829, primaryExternalId: 'FB:FBal0220761' },
	},
	{
		id: 4,
		relation: { name: 'has_selectable_marker' },
		constructCassetteAssociationObject: { id: 200133829, primaryExternalId: 'FB:FBal0220761' },
	},
];

const renderTable = (props) =>
	renderWithClient(
		<BrowserRouter>
			<ConstructCassettesTable associations={ASSOCIATIONS} {...props} />
		</BrowserRouter>
	);

describe('<ConstructCassettesTable />', () => {
	beforeEach(() => {
		search.mockReset();
		search.mockResolvedValue({ results: [STORED_CASSETTE], totalResults: 1 });
	});

	it('shows one row per association, with the stored cassette beside its relation', async () => {
		renderTable();

		expect(await screen.findAllByText('croc[JF02416]')).toHaveLength(2);
		expect(screen.getByText('has_transcriptional_unit')).toBeInTheDocument();
		expect(screen.getByText('has_selectable_marker')).toBeInTheDocument();
		expect(screen.getAllByText('is_regulated_by: UAS')).toHaveLength(2);
		expect(screen.getByText('Notes (1)')).toBeInTheDocument();
		expect(search).toHaveBeenCalledWith('cassette', 1, 0, [], {
			constructCassettesFilter: { id: { queryString: '200133829', tokenOperator: 'OR' } },
		});
	});

	it('groups and labels the association and cassette columns, leaving out the omitted cassette fields', async () => {
		renderTable();

		expect(await screen.findAllByText('Construct–Cassette Association')).toHaveLength(2);
		expect(screen.getByText('Cassette')).toBeInTheDocument();
		[
			'Association Relation',
			'Cassette Symbol',
			'Association Notes',
			'Association Evidence',
			'Association Updated By',
		].forEach((header) => expect(screen.getByText(header)).toBeInTheDocument());
		[
			'Cassette Unique ID',
			'Cassette References',
			'Cassette Placeholder',
			'Cassette Data Provider',
			'Cassette Updated By',
		].forEach((header) => expect(screen.queryByText(header)).not.toBeInTheDocument());
	});

	it('offers no actions without a deletion handler', async () => {
		renderTable();

		await screen.findAllByText('croc[JF02416]');
		expect(screen.queryByText('Actions')).not.toBeInTheDocument();
		expect(document.querySelector('.pi-trash')).toBeNull();
	});

	it('offers the cassette details and removes the row association', async () => {
		const user = userEvent.setup();
		const deletionHandler = vi.fn();
		renderTable({
			associations: ASSOCIATIONS.map((association, index) => ({ ...association, dataKey: `key-${index}` })),
			deletionHandler,
		});

		await screen.findAllByText('croc[JF02416]');
		expect(document.querySelectorAll('a[href="/cassette/FB:FBal0220761"]')).toHaveLength(2);

		await user.click(document.querySelectorAll('.pi-trash')[1].closest('button'));
		await waitFor(() => expect(deletionHandler).toHaveBeenCalledWith(expect.anything(), 'key-1'));
	});

	it('leaves the cassette columns of a new row empty until a cassette is picked', async () => {
		renderTable({
			associations: [
				{ dataKey: 'new', relation: null, constructCassetteAssociationObject: { primaryExternalId: 'typed text' } },
			],
		});

		expect(await screen.findByText('Association Relation')).toBeInTheDocument();
		expect(screen.queryByText('typed text')).not.toBeInTheDocument();
		expect(search).not.toHaveBeenCalled();
	});
});
