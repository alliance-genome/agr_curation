import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AddButton } from '../AddButton';
import { CloneButton } from '../CloneButton';
import { DeleteButton } from '../DeleteButton';
import { DeleteAction } from '../DeletionAction';
import { DuplicationAction } from '../DuplicationAction';
import { NewButton } from '../NewButton';
import { RowEditorAction } from '../RowEditorAction';

const hoverShowsTooltip = async (user, button, text) => {
	await user.hover(button);
	expect(await screen.findByText(text, { selector: '.p-tooltip-text' })).toBeInTheDocument();
};

describe('<DeleteAction />', () => {
	it('Is a red trash can with the tooltip Delete that passes the row key to the handler', async () => {
		const user = userEvent.setup();
		const deletionHandler = vi.fn();
		render(<DeleteAction deletionHandler={deletionHandler} id={7} />);

		const button = screen.getByRole('button', { name: 'Delete row' });
		expect(button).toHaveClass('p-button-text', 'p-button-danger');
		expect(button.querySelector('.pi-trash')).not.toBeNull();

		await user.click(button);
		expect(deletionHandler).toHaveBeenCalledWith(expect.anything(), 7);
		await hoverShowsTooltip(user, button, 'Delete');
	});

	it('Stays disabled when asked', () => {
		render(<DeleteAction deletionHandler={vi.fn()} id={7} disabled={true} />);

		expect(screen.getByRole('button', { name: 'Delete row' })).toBeDisabled();
	});
});

describe('<DuplicationAction />', () => {
	it('Is a green copy icon with a plus sign and the tooltip Clone that passes the row to the handler', async () => {
		const user = userEvent.setup();
		const handleDuplication = vi.fn();
		const row = { id: 3 };
		render(<DuplicationAction props={row} handleDuplication={handleDuplication} />);

		const button = screen.getByRole('button', { name: 'Clone row' });
		expect(button).toHaveClass('p-button-text', 'p-button-success');
		expect(button.querySelector('.p-button-icon .pi-copy')).not.toBeNull();
		expect(button.querySelector('.p-button-icon .pi-plus')).not.toBeNull();

		await user.click(button);
		expect(handleDuplication).toHaveBeenCalledWith(row);
		await hoverShowsTooltip(user, button, 'Clone');
	});

	it('Stays disabled when asked', () => {
		render(<DuplicationAction props={{}} handleDuplication={vi.fn()} disabled={true} />);

		expect(screen.getByRole('button', { name: 'Clone row' })).toBeDisabled();
	});
});

describe('<RowEditorAction />', () => {
	it('Shows a yellow Edit button that starts editing when the row is not being edited', async () => {
		const user = userEvent.setup();
		const onInitClick = vi.fn();
		render(<RowEditorAction rowEditor={{ editing: false, onInitClick }} />);

		const button = screen.getByRole('button', { name: 'Edit row' });
		expect(button).toHaveClass('p-button-text', 'p-button-warning');
		expect(button.querySelector('.pi-pencil')).not.toBeNull();
		expect(button).toHaveAttribute('data-p-row-editor-init', 'true');
		expect(screen.queryByRole('button', { name: 'Save row' })).toBeNull();

		await user.click(button);
		expect(onInitClick).toHaveBeenCalledTimes(1);
		await hoverShowsTooltip(user, button, 'Edit');
	});

	it('Shows a green Save and a red Cancel button while the row is being edited', async () => {
		const user = userEvent.setup();
		const onSaveClick = vi.fn();
		const onCancelClick = vi.fn();
		render(<RowEditorAction rowEditor={{ editing: true, onSaveClick, onCancelClick }} />);

		const saveButton = screen.getByRole('button', { name: 'Save row' });
		const cancelButton = screen.getByRole('button', { name: 'Cancel row edit' });
		expect(saveButton).toHaveClass('p-button-text', 'p-button-success');
		expect(saveButton.querySelector('.pi-check')).not.toBeNull();
		expect(saveButton).toHaveAttribute('data-p-row-editor-save', 'true');
		expect(cancelButton).toHaveClass('p-button-text', 'p-button-danger');
		expect(cancelButton.querySelector('.pi-times')).not.toBeNull();
		expect(screen.queryByRole('button', { name: 'Edit row' })).toBeNull();

		await user.click(saveButton);
		expect(onSaveClick).toHaveBeenCalledTimes(1);
		await user.click(cancelButton);
		expect(onCancelClick).toHaveBeenCalledTimes(1);
		await hoverShowsTooltip(user, saveButton, 'Save');
		await hoverShowsTooltip(user, cancelButton, 'Cancel');
	});

	it('Disables its buttons when asked', () => {
		render(<RowEditorAction rowEditor={{ editing: false, onInitClick: vi.fn() }} disabled={true} />);

		expect(screen.getByRole('button', { name: 'Edit row' })).toBeDisabled();
	});
});

describe('<NewButton />', () => {
	it('Is a green button with a plus icon and the given label', async () => {
		const user = userEvent.setup();
		const onClick = vi.fn();
		render(<NewButton label="New Gene" onClick={onClick} className="mr-2" />);

		const button = screen.getByRole('button', { name: 'New Gene' });
		expect(button).toHaveClass('p-button-success', 'mr-2');
		expect(button).not.toHaveClass('p-button-text');
		expect(button.querySelector('.pi-plus')).not.toBeNull();

		await user.click(button);
		expect(onClick).toHaveBeenCalledTimes(1);
	});

	it('Stays disabled when asked', () => {
		render(<NewButton label="New Gene" onClick={vi.fn()} disabled={true} />);

		expect(screen.getByRole('button', { name: 'New Gene' })).toBeDisabled();
	});
});

describe('<AddButton />', () => {
	it('Is a green text button with no icon and the given label', async () => {
		const user = userEvent.setup();
		const onClick = vi.fn();
		render(<AddButton label="Add Synonym" onClick={onClick} className="w-4" />);

		const button = screen.getByRole('button', { name: 'Add Synonym' });
		expect(button).toHaveClass('p-button-text', 'p-button-success', 'w-4');
		expect(button.querySelector('.p-button-icon')).toBeNull();

		await user.click(button);
		expect(onClick).toHaveBeenCalledTimes(1);
	});

	it('Stays disabled when asked', () => {
		render(<AddButton label="Add Synonym" onClick={vi.fn()} disabled={true} />);

		expect(screen.getByRole('button', { name: 'Add Synonym' })).toBeDisabled();
	});
});

describe('<CloneButton />', () => {
	it('Is a green text Clone button with the copy-plus icon and the tooltip Clone', async () => {
		const user = userEvent.setup();
		const onClick = vi.fn();
		render(<CloneButton onClick={onClick} />);

		const button = screen.getByRole('button', { name: 'Clone' });
		expect(button).toHaveClass('p-button-text', 'p-button-success');
		expect(button.querySelector('.p-button-icon .pi-copy')).not.toBeNull();
		expect(button.querySelector('.p-button-icon .pi-plus')).not.toBeNull();

		await user.click(button);
		expect(onClick).toHaveBeenCalledTimes(1);
		await hoverShowsTooltip(user, button, 'Clone');
	});

	it('Stays disabled when asked', () => {
		render(<CloneButton onClick={vi.fn()} disabled={true} />);

		expect(screen.getByRole('button', { name: 'Clone' })).toBeDisabled();
	});
});

describe('<DeleteButton />', () => {
	it('Is a red text Delete button with a trash can and the tooltip Delete', async () => {
		const user = userEvent.setup();
		const onClick = vi.fn();
		render(<DeleteButton onClick={onClick} />);

		const button = screen.getByRole('button', { name: 'Delete' });
		expect(button).toHaveClass('p-button-text', 'p-button-danger');
		expect(button.querySelector('.pi-trash')).not.toBeNull();

		await user.click(button);
		expect(onClick).toHaveBeenCalledTimes(1);
		await hoverShowsTooltip(user, button, 'Delete');
	});

	it('Stays disabled when asked', () => {
		render(<DeleteButton onClick={vi.fn()} disabled={true} />);

		expect(screen.getByRole('button', { name: 'Delete' })).toBeDisabled();
	});
});
