import { useState } from 'react';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';

const { getList, replaceList } = vi.hoisted(() => ({ getList: vi.fn(), replaceList: vi.fn() }));

vi.mock('../../../service/SequenceTargetingReagentSubResourceService', () => ({
	SequenceTargetingReagentSubResourceService: class {
		getList = getList;
		replaceList = replaceList;
	},
}));
vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService()
);
vi.mock('../../../service/useVocabularyTermSetService');

const { TargetedGenesEditDialog } = await import('../TargetedGenesEditDialog');

const association = {
	id: 21,
	relation: { id: 31, name: 'targets' },
	sequenceTargetingReagentGeneAssociationObject: {
		id: 12,
		primaryExternalId: 'ZFIN:ZDB-GENE-1',
		geneSymbol: { formatText: 'pax8', displayText: 'pax8' },
	},
	evidence: [],
	internal: false,
	obsolete: false,
};

const onSaved = vi.fn();

// The dialog as the table holds it: open for STR 7, closing through its own state
const Harness = () => {
	const [data, setData] = useState({ dialog: true, sequenceTargetingReagentId: 7 });
	return (
		<>
			<button onClick={() => setData((previous) => ({ ...previous, dialog: true }))}>Reopen</button>
			<TargetedGenesEditDialog data={data} setData={setData} onSaved={onSaved} />
		</>
	);
};

const findGene = () => screen.findByDisplayValue(/pax8/, {}, { timeout: 5000 });
const saveButton = () => screen.getByRole('button', { name: 'Save' });

describe('<TargetedGenesEditDialog />', () => {
	beforeEach(() => {
		[getList, replaceList, onSaved].forEach((stub) => stub.mockReset());
		getList.mockResolvedValue({ data: { entities: [association] } });
	});

	it('cannot be saved until the targeted genes are read', async () => {
		let resolveList;
		getList.mockReturnValue(new Promise((resolve) => (resolveList = resolve)));
		renderWithClient(<Harness />);

		expect(saveButton()).toBeDisabled();
		resolveList({ data: { entities: [association] } });

		await findGene();
		expect(saveButton()).toBeEnabled();
	});

	it('cannot be saved when the targeted genes could not be read', async () => {
		getList.mockRejectedValue(new Error('down'));
		renderWithClient(<Harness />);

		expect(await screen.findByText(/Could not load these targeted genes/)).toBeInTheDocument();
		expect(saveButton()).toBeDisabled();
	});

	it('saves a deleted targeted gene as an empty list, reports it and closes', async () => {
		const user = userEvent.setup();
		replaceList.mockResolvedValue({ data: { entities: [] } });
		renderWithClient(<Harness />);

		await user.click(within((await findGene()).closest('tr')).getByRole('button', { name: 'Delete row' }));
		await user.click(saveButton());

		await waitFor(() => expect(replaceList).toHaveBeenCalledWith(7, 'geneassociations', []));
		expect(onSaved).toHaveBeenCalledWith(7, []);
		await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
	});

	it("shows the API's error on its row and stays open", async () => {
		const user = userEvent.setup();
		replaceList.mockRejectedValue({
			response: {
				status: 400,
				data: {
					errorMessage: 'Could not update Targeted Genes for: [7]',
					supplementalData: {
						errorMap: { sequenceTargetingReagentGeneAssociations: { 0: { relation: 'Required field is empty' } } },
					},
				},
			},
		});
		renderWithClient(<Harness />);

		await findGene();
		await user.click(screen.getByRole('button', { name: 'Add Targeted Gene' }));
		await user.click(saveButton());

		expect(await screen.findByText('Required field is empty')).toBeInTheDocument();
		expect(screen.getByRole('dialog')).toBeInTheDocument();
		expect(onSaved).not.toHaveBeenCalled();
	});

	it('reads the targeted genes afresh when reopened, dropping unsaved edits', async () => {
		const user = userEvent.setup();
		renderWithClient(<Harness />);

		await user.click(within((await findGene()).closest('tr')).getByRole('button', { name: 'Delete row' }));
		await user.click(screen.getByRole('button', { name: 'Cancel' }));
		await user.click(screen.getByText('Reopen'));

		expect(await findGene()).toBeInTheDocument();
		expect(getList).toHaveBeenCalledTimes(2);
		expect(replaceList).not.toHaveBeenCalled();
	});
});
