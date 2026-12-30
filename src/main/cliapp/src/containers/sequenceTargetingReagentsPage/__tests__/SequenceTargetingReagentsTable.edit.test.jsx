import { MemoryRouter } from 'react-router-dom';
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { getDetailIdentifier } from '../../../utils/utils';
import { data } from '../mockData/mockData.js';
import { confirmDeletion } from './strDetailTestUtils';

const { search, saveSequenceTargetingReagent, deleteSequenceTargetingReagent, getList, replaceList } = vi.hoisted(
	() => ({
		search: vi.fn(),
		saveSequenceTargetingReagent: vi.fn(),
		deleteSequenceTargetingReagent: vi.fn(),
		getList: vi.fn(),
		replaceList: vi.fn(),
	})
);

vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService({ search })
);
vi.mock('../../../service/SequenceTargetingReagentService', () => ({
	SequenceTargetingReagentService: class {
		saveSequenceTargetingReagent = saveSequenceTargetingReagent;
		deleteSequenceTargetingReagent = deleteSequenceTargetingReagent;
	},
}));
vi.mock('../../../service/SequenceTargetingReagentSubResourceService', () => ({
	SequenceTargetingReagentSubResourceService: class {
		getList = getList;
		replaceList = replaceList;
	},
}));
vi.mock('../../../service/PersonSettingsService', () => ({
	PersonSettingsService: class {
		getUserSettings = () => Promise.resolve({ entity: null });
		saveUserSettings = () => Promise.resolve({});
	},
}));
vi.mock('../../../service/ValidationService', () => ({
	ValidationService: class {
		validate = () => Promise.resolve({ isError: false });
	},
}));
vi.mock('../../../service/useVocabularyTermSetService');
vi.mock('../../../service/useControlledVocabularyService');

const { SequenceTargetingReagentsTable } = await import('../SequenceTargetingReagentsTable');

const [str] = data.results;

const associations = [1, 2, 3].map((id) => ({
	id,
	relation: { id: 31, name: 'targets' },
	sequenceTargetingReagentGeneAssociationObject: {
		id: 100 + id,
		primaryExternalId: `ZFIN:ZDB-GENE-${id}`,
		geneSymbol: { formatText: `gene${id}`, displayText: `gene${id}` },
	},
	evidence: [],
	internal: false,
	obsolete: false,
}));

// Puts the STR's row in edit mode, as the pencil in its row does
const renderAndEdit = async (user) => {
	renderWithClient(
		<MemoryRouter>
			<SequenceTargetingReagentsTable />
		</MemoryRouter>
	);
	await screen.findByText('TALEN1-mir430', {}, { timeout: 5000 });
	await user.click(screen.getByRole('button', { name: 'Edit row' }));
	return screen.getByRole('button', { name: 'Save row' }).closest('tr');
};

const headerIndex = (name) =>
	screen.getAllByRole('columnheader').findIndex((header) => header.textContent.trim() === name);
const cellOf = (row, header) => row.children[headerIndex(header)];
const saveRow = async (user, row) => {
	await user.click(within(row).getByRole('button', { name: 'Save row' }));
	await waitFor(() => expect(saveSequenceTargetingReagent).toHaveBeenCalledTimes(1));
	return saveSequenceTargetingReagent.mock.calls[0][0];
};

describe('<SequenceTargetingReagentsTable /> row editing', () => {
	beforeEach(() => {
		localStorage.clear();
		[search, saveSequenceTargetingReagent, deleteSequenceTargetingReagent, getList, replaceList].forEach((stub) =>
			stub.mockReset()
		);
		search.mockImplementation(() => Promise.resolve(structuredClone(data)));
		saveSequenceTargetingReagent.mockImplementation((payload) =>
			Promise.resolve({ data: { entity: { ...structuredClone(str), ...payload } } })
		);
		getList.mockResolvedValue({ data: { entities: structuredClone(associations) } });
		replaceList.mockImplementation((id, path, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	afterEach(() => {
		vi.restoreAllMocks();
	});

	it("offers an editor in each of the ticket's columns and in no other", async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		const isEditable = (header) =>
			['textbox', 'combobox', 'button'].some((role) => within(cellOf(row, header)).queryAllByRole(role).length > 0);
		[
			'Name',
			'STR Type',
			'Synonyms',
			'Secondary IDs',
			'Cross References',
			'Taxon',
			'Targeted Genes',
			'Related Notes',
			'References',
			'Internal',
			'Obsolete',
		].forEach((header) => expect([header, isEditable(header)]).toEqual([header, true]));
		['Curie', 'Primary External ID', 'MOD Internal ID', 'Data Provider', 'Updated By', 'Date Created'].forEach(
			(header) => expect([header, isEditable(header)]).toEqual([header, false])
		);
		expect(within(row).getByRole('button', { name: 'Targeted Genes(7)' })).toBeInTheDocument();
		expect(within(row).getByRole('button', { name: 'Notes(1)' })).toBeInTheDocument();
		expect(within(row).getByRole('button', { name: 'Add Cross Reference' })).toBeInTheDocument();
	});

	it('opens the create page in a new tab from the New STR button, which is off while a row is edited', async () => {
		const user = userEvent.setup();
		const open = vi.spyOn(window, 'open').mockImplementation(() => null);
		await renderAndEdit(user);

		expect(screen.getByRole('button', { name: 'New STR' })).toBeDisabled();

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await user.click(screen.getByRole('button', { name: 'New STR' }));

		expect(open).toHaveBeenCalledWith('/sequencetargetingreagent/create', '_blank');
	});

	it("opens the create page for a copy of the row's STR, which is off while a row is edited", async () => {
		const user = userEvent.setup();
		const open = vi.spyOn(window, 'open').mockImplementation(() => null);
		await renderAndEdit(user);

		expect(screen.getByRole('button', { name: 'Clone row' })).toBeDisabled();

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await user.click(screen.getByRole('button', { name: 'Clone row' }));

		expect(open).toHaveBeenCalledWith(
			`/sequencetargetingreagent/create?from=${encodeURIComponent(getDetailIdentifier(str))}`,
			'_blank'
		);
	});

	it('says why a row without an identifier cannot be cloned, instead of opening an empty form', async () => {
		const unidentified = structuredClone(data);
		unidentified.results.forEach((result) => {
			['curie', 'primaryExternalId', 'modInternalId'].forEach((field) => delete result[field]);
		});
		search.mockResolvedValue(unidentified);
		const user = userEvent.setup();
		const open = vi.spyOn(window, 'open').mockImplementation(() => null);
		await renderAndEdit(user);
		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));

		await user.click(screen.getByRole('button', { name: 'Clone row' }));

		expect(await screen.findByText('STR not cloned:')).toBeInTheDocument();
		expect(open).not.toHaveBeenCalled();
	});

	it('deletes a row once confirmed', async () => {
		deleteSequenceTargetingReagent.mockResolvedValue({ isSuccess: true, isError: false });
		const user = userEvent.setup();
		await renderAndEdit(user);
		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));

		await user.click(screen.getByRole('button', { name: 'Delete row' }));
		await confirmDeletion(user);

		await waitFor(() => expect(screen.queryByText('TALEN1-mir430')).not.toBeInTheDocument());
		expect(deleteSequenceTargetingReagent.mock.calls[0][0].id).toBe(str.id);
	});

	it('keeps a row the API refuses to delete, and shows why', async () => {
		const message = 'STR is in use and cannot be deleted: STR is used by cassette(s)';
		deleteSequenceTargetingReagent.mockResolvedValue({ isSuccess: false, isError: true, message });
		const user = userEvent.setup();
		await renderAndEdit(user);
		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));

		await user.click(screen.getByRole('button', { name: 'Delete row' }));
		await confirmDeletion(user);

		expect(await screen.findByText(message)).toBeInTheDocument();
		expect(screen.getByText('TALEN1-mir430')).toBeInTheDocument();
	});

	it('deprecates a row, keeping its lists', async () => {
		const user = userEvent.setup();
		await renderAndEdit(user);
		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));

		await user.click(screen.getByRole('button', { name: 'Delete row' }));
		await user.click(await screen.findByRole('button', { name: 'Deprecate' }));

		await waitFor(() => expect(saveSequenceTargetingReagent).toHaveBeenCalledTimes(1));
		const payload = saveSequenceTargetingReagent.mock.calls[0][0];
		expect(payload).toMatchObject({ id: str.id, name: str.name, obsolete: true });
		expect(payload.synonyms).toEqual(str.synonyms ?? []);
		expect(payload.relatedNotes).toHaveLength(str.relatedNotes.length);
		expect(deleteSequenceTargetingReagent).not.toHaveBeenCalled();
	});

	it('sends an unchanged row with every list, and without the targeted genes the API computes', async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		const payload = await saveRow(user, row);

		/* eslint-disable-next-line no-unused-vars */
		const { targetedGenesPreview, targetedGeneCount, ...fields } = str;
		expect(payload).toEqual({ ...fields, crossReferences: [], references: [] });
		expect(await screen.findByText('Row Updated')).toBeInTheDocument();
	});

	it('saves an edited name and a cleared STR type', async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		fireEvent.change(within(cellOf(row, 'Name')).getByRole('textbox'), { target: { value: 'TALEN1-renamed' } });
		fireEvent.change(within(cellOf(row, 'STR Type')).getByRole('combobox'), { target: { value: '' } });

		const payload = await saveRow(user, row);
		expect(payload.name).toBe('TALEN1-renamed');
		expect(payload.strType).toBeNull();
	});

	it('keeps a synonym with a comma whole', async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		await user.click(within(row).getByRole('button', { name: 'Synonyms(1)' }));
		await user.click(await screen.findByRole('button', { name: 'New Synonym' }));
		const dialog = screen.getByRole('dialog');
		fireEvent.change(within(dialog).getAllByRole('textbox')[1], { target: { value: '12MO, targets intron 2' } });
		await user.click(within(dialog).getByRole('button', { name: 'Keep Edits' }));

		expect(await within(row).findByRole('button', { name: 'Synonyms(2)' })).toBeInTheDocument();
		expect(saveSequenceTargetingReagent).not.toHaveBeenCalled();
		const payload = await saveRow(user, row);
		expect(payload.synonyms).toEqual(['TALEN1', '12MO, targets intron 2']);
	});

	it("offers the STR note types in the row's notes", async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		await user.click(within(row).getByRole('button', { name: 'Notes(1)' }));
		const dialog = await screen.findByRole('dialog');
		await user.click(await within(dialog).findByRole('button', { name: 'comment' }));

		// The open menu counts as hidden here, because jsdom has no layout
		const menu = await screen.findByRole('listbox', { hidden: true });
		const options = within(menu).getAllByRole('option', { hidden: true });
		expect(options.map((item) => item.textContent.trim())).toEqual(['str_note_type_alpha', 'str_note_type_beta']);
	});

	it("shows the API's error on its field and keeps the row in edit mode", async () => {
		const user = userEvent.setup();
		saveSequenceTargetingReagent.mockRejectedValue({
			response: {
				status: 400,
				data: { errorMessage: 'Could not update STR', errorMessages: { strType: 'Not a valid entry' } },
			},
		});
		const row = await renderAndEdit(user);

		await saveRow(user, row);

		const editedRow = (await screen.findByRole('button', { name: 'Save row' })).closest('tr');
		await waitFor(() => expect(cellOf(editedRow, 'STR Type')).toHaveTextContent('Not a valid entry'));
		expect(cellOf(editedRow, 'Name')).not.toHaveTextContent('Not a valid entry');
	});

	it('shows the saved targeted genes, also after the row is cancelled', async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		await user.click(within(row).getByRole('button', { name: 'Targeted Genes(7)' }));
		const dialog = await screen.findByRole('dialog');
		const input = await within(dialog).findByDisplayValue(/gene1/, {}, { timeout: 5000 });
		expect(getList).toHaveBeenCalledWith(str.id, 'geneassociations');
		await user.click(within(input.closest('tr')).getByRole('button', { name: 'Delete row' }));
		await user.click(within(dialog).getByRole('button', { name: 'Save' }));

		await waitFor(() => expect(replaceList).toHaveBeenCalledTimes(1));
		expect(replaceList.mock.calls[0][2].map(({ id }) => id)).toEqual([2, 3]);
		expect(await within(row).findByRole('button', { name: 'Targeted Genes(2)' })).toBeInTheDocument();

		await user.click(within(row).getByRole('button', { name: 'Cancel row edit' }));

		expect(await screen.findByText('targets: gene2')).toBeInTheDocument();
		expect(screen.getByText('targets: gene3')).toBeInTheDocument();
		expect(screen.queryByText('targets: dre-mir-430a-1')).not.toBeInTheDocument();
		expect(screen.queryByText(/and \d+ more/)).not.toBeInTheDocument();
		expect(saveSequenceTargetingReagent).not.toHaveBeenCalled();
	});

	it('says that only the targeted genes are not saved with the row', async () => {
		const user = userEvent.setup();
		const row = await renderAndEdit(user);

		const tooltipIn = (header) =>
			cellOf(row, header).querySelector('[data-pr-tooltip]').getAttribute('data-pr-tooltip');
		expect(tooltipIn('Targeted Genes')).toContain('saved to the database by their own pop-up');
		['Synonyms', 'Cross References', 'Related Notes'].forEach((header) =>
			expect(tooltipIn(header)).toContain('once the entire STR is saved')
		);
	});

	it("keeps a row's saved targeted genes when another row is saved before its response arrives", async () => {
		const user = userEvent.setup();
		const otherStr = { ...structuredClone(str), id: 2002, name: 'TALEN2-other', targetedGeneCount: 1 };
		otherStr.targetedGenesPreview = [{ relation: 'targets', geneSymbol: 'other-gene', geneIdentifier: 'ZFIN:9' }];
		search.mockImplementation(() =>
			Promise.resolve({ results: structuredClone([str, otherStr]), totalResults: 2, returnedRecords: 2 })
		);
		const responses = [];
		saveSequenceTargetingReagent.mockImplementation(
			(payload) =>
				new Promise((resolve) => {
					responses.push((stored) => resolve({ data: { entity: { ...structuredClone(stored), ...payload } } }));
				})
		);
		renderWithClient(
			<MemoryRouter>
				<SequenceTargetingReagentsTable />
			</MemoryRouter>
		);
		const rowOf = (name) => screen.getByText(name).closest('tr');
		await screen.findByText('TALEN1-mir430', {}, { timeout: 5000 });

		await user.click(within(rowOf('TALEN1-mir430')).getByRole('button', { name: 'Edit row' }));
		await user.click(screen.getByRole('button', { name: 'Targeted Genes(7)' }));
		const dialog = await screen.findByRole('dialog');
		const input = await within(dialog).findByDisplayValue(/gene1/, {}, { timeout: 5000 });
		await user.click(within(input.closest('tr')).getByRole('button', { name: 'Delete row' }));
		await user.click(within(dialog).getByRole('button', { name: 'Save' }));
		await screen.findByRole('button', { name: 'Targeted Genes(2)' });

		await user.click(screen.getByRole('button', { name: 'Save row' }));
		await waitFor(() => expect(responses).toHaveLength(1));
		await user.click(within(rowOf('TALEN2-other')).getByRole('button', { name: 'Edit row' }));
		await user.click(screen.getByRole('button', { name: 'Save row' }));
		await waitFor(() => expect(responses).toHaveLength(2));

		const preview = ['gene2', 'gene3'].map((geneSymbol) => ({ relation: 'targets', geneSymbol }));
		responses[0]({ ...str, targetedGenesPreview: preview, targetedGeneCount: 2 });
		responses[1](otherStr);

		expect(await screen.findByText('Row Updated')).toBeInTheDocument();
		const row = rowOf('TALEN1-mir430');
		expect(within(row).getByText('targets: gene2')).toBeInTheDocument();
		expect(within(row).getByText('targets: gene3')).toBeInTheDocument();
		expect(within(row).queryByText(/and \d+ more/)).not.toBeInTheDocument();
		expect(within(rowOf('TALEN2-other')).getByText('targets: other-gene')).toBeInTheDocument();

		// The table may not redraw the first row until it is edited again
		await user.click(within(row).getByRole('button', { name: 'Edit row' }));
		expect(await screen.findByRole('button', { name: 'Targeted Genes(2)' })).toBeInTheDocument();
	});

	it("keeps targeted genes saved while the row's own save was still running", async () => {
		const user = userEvent.setup();
		let respond;
		saveSequenceTargetingReagent.mockImplementation(
			() => new Promise((resolve) => (respond = () => resolve({ data: { entity: structuredClone(str) } })))
		);
		const row = await renderAndEdit(user);
		await saveRow(user, row);

		await user.click(await screen.findByRole('button', { name: 'Edit row' }));
		await user.click(await screen.findByRole('button', { name: 'Targeted Genes(7)' }));
		const dialog = await screen.findByRole('dialog');
		const input = await within(dialog).findByDisplayValue(/gene1/, {}, { timeout: 5000 });
		await user.click(within(input.closest('tr')).getByRole('button', { name: 'Delete row' }));
		await user.click(within(dialog).getByRole('button', { name: 'Save' }));
		await screen.findByRole('button', { name: 'Targeted Genes(2)' });

		respond();
		await screen.findByText('Row Updated');
		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));

		expect(await screen.findByText('targets: gene2')).toBeInTheDocument();
		expect(screen.getByText('targets: gene3')).toBeInTheDocument();
		expect(screen.queryByText('targets: dre-mir-430a-1')).not.toBeInTheDocument();
	});
});
