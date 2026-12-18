import { Button } from 'primereact/button';

/**
 * The buttons of a row editor column, for a PrimeReact `Column` with `rowEditor` set, given as its `body`:
 * a yellow Edit button, or a green Save and a red Cancel button while the row is being edited. The Edit and Save
 * buttons carry the data attributes PrimeReact looks for to move keyboard focus between them.
 *
 * @param {Object} props
 * @param {Object} props.rowEditor - the `rowEditor` options PrimeReact passes to the column body
 * @param {boolean} props.rowEditor.editing - whether the row is being edited
 * @param {(event: Object) => void} [props.rowEditor.onInitClick] - starts editing the row
 * @param {(event: Object) => void} [props.rowEditor.onSaveClick] - saves the row
 * @param {(event: Object) => void} [props.rowEditor.onCancelClick] - cancels editing the row
 * @param {boolean} [props.disabled]
 */
export const RowEditorAction = ({ rowEditor, disabled }) => {
	if (rowEditor.editing) {
		return (
			<>
				<Button
					icon="pi pi-check"
					className="p-button-text p-button-success p-0 text-base"
					aria-label="Save row"
					data-p-row-editor-save="true"
					tooltip="Save"
					disabled={disabled}
					onClick={rowEditor.onSaveClick}
				/>
				<Button
					icon="pi pi-times"
					className="p-button-text p-button-danger p-0 text-base"
					aria-label="Cancel row edit"
					tooltip="Cancel"
					disabled={disabled}
					onClick={rowEditor.onCancelClick}
				/>
			</>
		);
	}

	return (
		<Button
			icon="pi pi-pencil"
			className="p-button-text p-button-warning p-0 text-base"
			aria-label="Edit row"
			data-p-row-editor-init="true"
			tooltip="Edit"
			disabled={disabled}
			onClick={rowEditor.onInitClick}
		/>
	);
};
