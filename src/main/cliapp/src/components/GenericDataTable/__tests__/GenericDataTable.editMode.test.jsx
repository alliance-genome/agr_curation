import { act, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { columns, editFirstClosedRow, mutate, renderTable, tableWith } from './genericDataTableTestUtils';

const rejectedSave = { response: { data: { errorMessage: 'Could not update', errorMessages: {} } } };

const lastRowButton = (name) => screen.getAllByRole('button', { name }).at(-1);

/** Waits until paging, the column picker, filters, sorting and the last row's Delete and Clone are all on, or all off. */
const expectTableControls = (areOn) =>
	waitFor(() => {
		expect(screen.queryAllByRole('button', { name: 'Next Page' })).toHaveLength(areOn ? 1 : 0);

		expect(screen.getByRole('combobox', { name: 'columnToggle' }).disabled).toBe(!areOn);

		const [titleRow, filterRow] = screen.getAllByRole('row');
		const filterFields = within(filterRow).getAllByRole('textbox');
		expect(filterFields.map((filterField) => filterField.disabled)).toEqual(columns.map(() => !areOn));
		const sortableHeaders = within(titleRow)
			.getAllByRole('columnheader')
			.filter((columnHeader) => columnHeader.hasAttribute('aria-sort'));
		expect(sortableHeaders).toHaveLength(areOn ? columns.length : 0);

		expect(lastRowButton('Delete row').disabled).toBe(!areOn);
		expect(lastRowButton('Clone row').disabled).toBe(!areOn);
	});

describe('<GenericDataTable /> edit mode', () => {
	beforeEach(() => mutate.mockReset());

	it('turns the table controls off while a row is open, until it is cancelled', async () => {
		const user = userEvent.setup();
		renderTable();
		await expectTableControls(true);

		await editFirstClosedRow(user);
		await expectTableControls(false);

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await expectTableControls(true);
	});

	it('keeps them off until the last open row is closed', async () => {
		const user = userEvent.setup();
		renderTable();
		await editFirstClosedRow(user);
		await editFirstClosedRow(user);
		await expectTableControls(false);

		await user.click(screen.getAllByRole('button', { name: 'Cancel row edit' })[0]);
		await waitFor(() => expect(screen.getAllByRole('button', { name: 'Cancel row edit' })).toHaveLength(1));
		await expectTableControls(false);

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await expectTableControls(true);
	});

	it('keeps them off when the rows reload and the open row is still shown', async () => {
		const user = userEvent.setup();
		const { rerender } = renderTable();
		await editFirstClosedRow(user);
		await expectTableControls(false);

		rerender(
			tableWith({
				entities: [
					{ id: 2, curie: 'AGRKB:2', name: 'second row' },
					{ id: 1, curie: 'AGRKB:1', name: 'reloaded row' },
					{ id: 3, curie: 'AGRKB:3', name: 'new row' },
				],
			})
		);
		expect(await screen.findByText('new row')).toBeInTheDocument();
		expect(screen.getAllByRole('button', { name: 'Cancel row edit' })).toHaveLength(1);
		await expectTableControls(false);
	});

	it('turns them on when the row is saved, and off again when the server rejects the save', async () => {
		const user = userEvent.setup();
		renderTable();
		await editFirstClosedRow(user);

		await user.click(screen.getByRole('button', { name: 'Save row' }));
		await expectTableControls(true);
		expect(mutate).toHaveBeenCalledTimes(1);
		expect(mutate.mock.calls[0][0]).toMatchObject({ id: 1, curie: 'AGRKB:1' });

		const [, { onError }] = mutate.mock.calls[0];
		act(() => onError(rejectedSave));
		await expectTableControls(false);
	});

	it('leaves them on when a deprecation fails with no row open', async () => {
		const user = userEvent.setup();
		renderTable({ deprecateOption: true });

		await user.click(lastRowButton('Delete row'));
		await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Deprecate' }));
		expect(mutate).toHaveBeenCalledTimes(1);
		expect(mutate.mock.calls[0][0]).toMatchObject({ id: 2, obsolete: true });

		const [, { onError }] = mutate.mock.calls[0];
		act(() => onError(rejectedSave));
		await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
		await expectTableControls(true);
	});
});
