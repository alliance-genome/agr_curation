import { fireEvent, render, waitFor } from '@testing-library/react';
import { AssociatedSTRsEditDialog } from '../associatedSTRs/AssociatedSTRsEditDialog';
import {
	getCellByHeader,
	selectInColumn,
	clickDeleteInRow,
	typeInColumn,
} from '../../allelesPage/__tests__/alleleFormTestUtils';

const { validate } = vi.hoisted(() => ({ validate: vi.fn() }));
vi.mock('../../../service/ValidationService', () => ({
	ValidationService: class {
		validate = validate;
	},
}));

// The STR autosuggest searches as the curator types; nothing is found.
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

const CONTAINS = { id: 1, name: 'contains' };
const TARGETS = { id: 2, name: 'targets' };
vi.mock('../../../service/useVocabularyTermSetService', () => ({
	useVocabularyTermSetService: () => [CONTAINS, TARGETS],
}));

const firstStr = { id: 21, name: 'morpholino-1', primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1' };
const secondStr = { id: 22, name: 'morpholino-2', primaryExternalId: 'ZFIN:ZDB-MRPHLNO-2' };

const firstAssociation = {
	id: 11,
	relation: CONTAINS,
	agmSequenceTargetingReagentAssociationObject: firstStr,
	internal: false,
	obsolete: false,
	createdBy: { uniqueId: 'creator@example.org' },
	dateCreated: '2026-01-02T03:04:05Z',
	updatedBy: { uniqueId: 'updater@example.org' },
	dateUpdated: '2026-02-03T04:05:06Z',
};
const secondAssociation = {
	id: 12,
	relation: CONTAINS,
	agmSequenceTargetingReagentAssociationObject: secondStr,
	internal: false,
	obsolete: false,
};

const renderDialog = async (originalAssociatedSTRs = [firstAssociation, secondAssociation], isInEdit = true) => {
	const editorCallback = vi.fn();
	const setErrorMessagesMainRow = vi.fn();
	const setOriginalAssociatedSTRsData = vi.fn();
	const result = render(
		<AssociatedSTRsEditDialog
			originalAssociatedSTRsData={{
				originalAssociatedSTRs,
				isInEdit,
				dialog: true,
				rowIndex: 3,
				mainRowProps: { editorCallback },
			}}
			setOriginalAssociatedSTRsData={setOriginalAssociatedSTRsData}
			errorMessagesMainRow={{}}
			setErrorMessagesMainRow={setErrorMessagesMainRow}
		/>
	);

	// The dialog clones its rows and assigns their dataKeys in onShow, at the end of the open transition.
	await waitFor(() => {
		const rows = result.baseElement.querySelectorAll('tbody tr');
		expect(rows).toHaveLength(originalAssociatedSTRs.length);
		expect(rows[0].querySelectorAll('td').length).toBeGreaterThan(1);
	});

	return { ...result, editorCallback, setErrorMessagesMainRow, setOriginalAssociatedSTRsData };
};

const clickButton = (baseElement, label) => {
	const button = [...baseElement.querySelectorAll('button')].find(
		(candidate) => candidate.textContent.trim() === label
	);
	if (!button) throw new Error(`No button labelled "${label}"`);
	fireEvent.click(button);
};

const dropdownLabel = (baseElement, header, rowIndex) =>
	getCellByHeader(baseElement, header, rowIndex).querySelector('.p-dropdown-label').textContent.trim();

const strInputValue = (baseElement, rowIndex) =>
	getCellByHeader(baseElement, 'STR', rowIndex).querySelector('input').value;

describe('<AssociatedSTRsEditDialog />', () => {
	beforeEach(() => {
		validate.mockReset();
		validate.mockResolvedValue({ isSuccess: true, isError: false, data: {} });
	});

	it('opens with every association editable and its audit fields shown', async () => {
		const { baseElement } = await renderDialog();

		expect(dropdownLabel(baseElement, 'Relation', 0)).toBe('contains');
		expect(strInputValue(baseElement, 0)).toBe('morpholino-1 (ZFIN:ZDB-MRPHLNO-1)');
		expect(dropdownLabel(baseElement, 'Internal', 0)).toBe('false');
		expect(dropdownLabel(baseElement, 'Obsolete', 0)).toBe('false');
		expect(getCellByHeader(baseElement, 'Updated By', 0).textContent).toBe('updater@example.org');
		expect(strInputValue(baseElement, 1)).toBe('morpholino-2 (ZFIN:ZDB-MRPHLNO-2)');
	});

	it('checks each row and hands the edited rows to the row editor, marking the cell pending', async () => {
		const { baseElement, editorCallback, setErrorMessagesMainRow } = await renderDialog();

		selectInColumn(baseElement, 'Relation', 'targets', 1);
		selectInColumn(baseElement, 'Obsolete', 'true', 1);
		clickButton(baseElement, 'Keep Edits');

		await waitFor(() => expect(editorCallback).toHaveBeenCalled());
		expect(validate).toHaveBeenCalledTimes(2);
		expect(validate).toHaveBeenCalledWith('agmstrassociation', expect.objectContaining({ id: 12 }));
		const validatedFirstRow = validate.mock.calls.find(([, association]) => association.id === 11)[1];
		expect(validatedFirstRow).not.toHaveProperty('updatedBy');
		expect(validatedFirstRow).not.toHaveProperty('createdBy');
		expect(validatedFirstRow).not.toHaveProperty('dateCreated');
		expect(validatedFirstRow).not.toHaveProperty('dateUpdated');
		expect(editorCallback).toHaveBeenCalledWith([
			firstAssociation,
			{ ...secondAssociation, relation: TARGETS, obsolete: true },
		]);
		expect(setErrorMessagesMainRow).toHaveBeenCalledWith({
			3: { agmSequenceTargetingReagentAssociations: { severity: 'warn', message: 'Pending Edits!' } },
		});
	});

	it('removes a deleted association', async () => {
		const { baseElement, editorCallback } = await renderDialog();

		clickDeleteInRow(baseElement, 0);
		await waitFor(() => expect(baseElement.querySelectorAll('tbody tr')).toHaveLength(1));
		clickButton(baseElement, 'Keep Edits');

		await waitFor(() => expect(editorCallback).toHaveBeenCalledWith([secondAssociation]));
	});

	it('adds a new row and shows its validation errors on that row, without keeping the edits', async () => {
		const { baseElement, editorCallback } = await renderDialog();
		validate.mockImplementation((endpoint, association) =>
			Promise.resolve(
				association.id
					? { isSuccess: true, isError: false, data: {} }
					: { isSuccess: false, isError: true, data: { relation: 'Required field' } }
			)
		);

		clickButton(baseElement, 'Add STR');
		await waitFor(() => expect(baseElement.querySelectorAll('tbody tr')).toHaveLength(3));
		clickButton(baseElement, 'Keep Edits');

		await waitFor(() => expect(getCellByHeader(baseElement, 'Relation', 0).textContent).toContain('Required field'));
		expect(getCellByHeader(baseElement, 'Relation', 1).textContent).not.toContain('Required field');
		expect(editorCallback).not.toHaveBeenCalled();
	});

	it('flags a second row with the same relation and STR as a duplicate', async () => {
		const duplicate = { ...secondAssociation, id: 13, agmSequenceTargetingReagentAssociationObject: firstStr };
		const { baseElement, editorCallback } = await renderDialog([firstAssociation, duplicate]);

		clickButton(baseElement, 'Keep Edits');

		await waitFor(() =>
			expect(getCellByHeader(baseElement, 'STR', 1).textContent).toContain('Duplicate entries found')
		);
		expect(getCellByHeader(baseElement, 'STR', 0).textContent).not.toContain('Duplicate entries found');
		expect(editorCallback).not.toHaveBeenCalled();
	});

	it('flags the new row, not the stored one, when a new row repeats a stored row', async () => {
		const newDuplicate = {
			relation: CONTAINS,
			agmSequenceTargetingReagentAssociationObject: firstStr,
			internal: false,
			obsolete: false,
		};
		const { baseElement, editorCallback } = await renderDialog([newDuplicate, firstAssociation]);

		clickButton(baseElement, 'Keep Edits');

		await waitFor(() =>
			expect(getCellByHeader(baseElement, 'STR', 0).textContent).toContain('Duplicate entries found')
		);
		expect(getCellByHeader(baseElement, 'STR', 1).textContent).not.toContain('Duplicate entries found');
		expect(editorCallback).not.toHaveBeenCalled();
	});

	it('accepts the same STR under a different relation', async () => {
		const otherRelation = {
			...secondAssociation,
			relation: TARGETS,
			agmSequenceTargetingReagentAssociationObject: firstStr,
		};
		const { baseElement, editorCallback } = await renderDialog([firstAssociation, otherRelation]);

		clickButton(baseElement, 'Keep Edits');

		await waitFor(() => expect(editorCallback).toHaveBeenCalledWith([firstAssociation, otherRelation]));
	});

	it('stays closed when not opened from the row editor', () => {
		render(
			<AssociatedSTRsEditDialog
				originalAssociatedSTRsData={{ originalAssociatedSTRs: [firstAssociation], dialog: true, isInEdit: false }}
				setOriginalAssociatedSTRsData={vi.fn()}
				errorMessagesMainRow={{}}
				setErrorMessagesMainRow={vi.fn()}
			/>
		);

		expect(document.querySelector('.p-dialog')).toBeNull();
	});

	it('asks for an STR picked from the autosuggest when one is only typed', async () => {
		const { baseElement, editorCallback } = await renderDialog([firstAssociation]);

		typeInColumn(baseElement, 'STR', 'typed-str', 0);
		clickButton(baseElement, 'Keep Edits');

		await waitFor(() =>
			expect(getCellByHeader(baseElement, 'STR', 0).textContent).toContain('Select from the autosuggest')
		);
		expect(validate).not.toHaveBeenCalled();
		expect(editorCallback).not.toHaveBeenCalled();
	});

	it('shows a rejection that names no field on the row STR', async () => {
		const { baseElement, editorCallback } = await renderDialog([firstAssociation]);
		validate.mockResolvedValue({ isSuccess: false, isError: true, data: undefined });

		clickButton(baseElement, 'Keep Edits');

		await waitFor(() => expect(getCellByHeader(baseElement, 'STR', 0).textContent).toContain('Not a valid entry'));
		expect(editorCallback).not.toHaveBeenCalled();
	});

	it('closes on Cancel without handing back any rows', async () => {
		const { baseElement, editorCallback, setOriginalAssociatedSTRsData } = await renderDialog();

		selectInColumn(baseElement, 'Obsolete', 'true', 0);
		clickButton(baseElement, 'Cancel');

		expect(setOriginalAssociatedSTRsData).toHaveBeenCalled();
		const closeUpdate = setOriginalAssociatedSTRsData.mock.calls[0][0];
		expect(closeUpdate({ dialog: true, isInEdit: true })).toEqual({ dialog: false, isInEdit: true });
		expect(editorCallback).not.toHaveBeenCalled();
	});
});
