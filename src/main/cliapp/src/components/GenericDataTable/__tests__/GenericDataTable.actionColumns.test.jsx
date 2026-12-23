import { act, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { columns, editFirstClosedRow, mutate, renderTable, tableWith } from './genericDataTableTestUtils';

const ACTION_COLUMN_COUNT = 4;

describe('<GenericDataTable /> action columns', () => {
	it('leaves the filter cells of the action columns empty', () => {
		renderTable();

		const [titleRow, filterRow] = screen.getAllByRole('row');
		expect(filterRow.children).toHaveLength(titleRow.children.length);
		expect(filterRow.children).toHaveLength(ACTION_COLUMN_COUNT + columns.length);

		[...filterRow.children].slice(0, ACTION_COLUMN_COUNT).forEach((filterCell) => {
			expect(filterCell.textContent).toBe('');
			expect(filterCell.querySelector('input, button, i, svg')).toBeNull();
		});
		expect(screen.queryByText('Filters')).toBeNull();
	});

	it('keeps the filter field and icon of each data column', () => {
		renderTable();

		const filterRow = screen.getAllByRole('row')[1];
		[...filterRow.children].slice(ACTION_COLUMN_COUNT).forEach((filterCell) => {
			expect(within(filterCell).getByRole('textbox')).toBeInTheDocument();
			expect(filterCell.querySelector('.pi-filter')).toBeInTheDocument();
		});
	});
});

describe('<GenericDataTable /> room for the Save and Cancel buttons', () => {
	beforeEach(() => mutate.mockReset());

	const expectRowOpen = (isRowOpen) =>
		waitFor(() => expect(document.querySelectorAll('.p-datatable.row-open')).toHaveLength(isRowOpen ? 1 : 0));

	it('is made while a row is being edited, until it is cancelled', async () => {
		const user = userEvent.setup();
		renderTable();
		await expectRowOpen(false);

		await editFirstClosedRow(user);
		await expectRowOpen(true);

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await expectRowOpen(false);
	});

	it('is kept until the last open row is closed', async () => {
		const user = userEvent.setup();
		renderTable();
		await editFirstClosedRow(user);
		await editFirstClosedRow(user);
		expect(screen.getAllByRole('button', { name: 'Cancel row edit' })).toHaveLength(2);
		await expectRowOpen(true);

		await user.click(screen.getAllByRole('button', { name: 'Cancel row edit' })[0]);
		await waitFor(() => expect(screen.getAllByRole('button', { name: 'Cancel row edit' })).toHaveLength(1));
		await expectRowOpen(true);

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await expectRowOpen(false);
	});

	it('is dropped when the open row is no longer in the table', async () => {
		const user = userEvent.setup();
		const { rerender } = renderTable();
		await editFirstClosedRow(user);
		await expectRowOpen(true);

		rerender(tableWith({ entities: [{ id: 3, curie: 'AGRKB:3', name: 'third row' }] }));
		await expectRowOpen(false);
	});

	it('is dropped when the row is saved, and made again when the save fails', async () => {
		const user = userEvent.setup();
		renderTable();
		await editFirstClosedRow(user);

		await user.click(screen.getByRole('button', { name: 'Save row' }));
		await expectRowOpen(false);
		expect(mutate).toHaveBeenCalledTimes(1);

		const [, { onError }] = mutate.mock.calls[0];
		act(() => onError({ response: { data: { errorMessage: 'Could not update', errorMessages: {} } } }));
		await expectRowOpen(true);
		expect(screen.getByRole('button', { name: 'Cancel row edit' })).toBeInTheDocument();
	});
});
