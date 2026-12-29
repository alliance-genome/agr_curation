import { useState } from 'react';
import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { PlainSynonymsEditDialog } from '../PlainSynonymsEditDialog';

const editorCallback = vi.fn();
const setErrorMessages = vi.fn();

const Harness = ({ synonyms }) => {
	const [data, setData] = useState({
		dialog: true,
		originalSynonyms: synonyms,
		rowIndex: 0,
		mainRowProps: { editorCallback },
	});
	return (
		<PlainSynonymsEditDialog
			originalSynonymsData={data}
			setOriginalSynonymsData={setData}
			errorMessagesMainRow={{}}
			setErrorMessagesMainRow={setErrorMessages}
		/>
	);
};

const inputs = () => within(screen.getByRole('dialog')).getAllByRole('textbox');
const type = (index, value) => fireEvent.change(inputs()[index], { target: { value } });
const keepEdits = (user) => user.click(screen.getByRole('button', { name: 'Keep Edits' }));

describe('<PlainSynonymsEditDialog />', () => {
	beforeEach(() => {
		editorCallback.mockReset();
		setErrorMessages.mockReset();
	});

	it('hands back edited, trimmed synonyms and marks the row as pending', async () => {
		const user = userEvent.setup();
		render(<Harness synonyms={['MO1, splice', 'MO2']} />);

		type(1, ' MO3, start ');
		await keepEdits(user);

		expect(editorCallback).toHaveBeenCalledWith(['MO1, splice', 'MO3, start']);
		expect(setErrorMessages).toHaveBeenCalledWith({
			0: { synonyms: { severity: 'warn', message: 'Pending Edits!' } },
		});
		expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
	});

	it('refuses a blank and a repeated synonym', async () => {
		const user = userEvent.setup();
		render(<Harness synonyms={['MO1', 'MO2']} />);

		type(1, 'MO1 ');
		await user.click(screen.getByRole('button', { name: 'New Synonym' }));
		await keepEdits(user);

		expect(await screen.findByText('Duplicate entries found')).toBeInTheDocument();
		expect(screen.getByText('Required field is empty')).toBeInTheDocument();
		expect(editorCallback).not.toHaveBeenCalled();
	});

	it('deletes every synonym', async () => {
		const user = userEvent.setup();
		render(<Harness synonyms={['MO1']} />);

		await user.click(inputs()[0].closest('tr').querySelector('.pi-trash').closest('button'));
		await keepEdits(user);

		expect(editorCallback).toHaveBeenCalledWith([]);
	});

	it('opens empty for a row without synonyms, and changes nothing when cancelled', async () => {
		const user = userEvent.setup();
		render(<Harness />);

		await user.click(screen.getByRole('button', { name: 'New Synonym' }));
		type(0, 'MO1');
		await user.click(screen.getByRole('button', { name: 'Cancel' }));

		expect(editorCallback).not.toHaveBeenCalled();
		expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
	});
});
