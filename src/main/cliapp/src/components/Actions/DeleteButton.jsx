import { Button } from 'primereact/button';

/**
 * A red text "Delete" button, with a trash can icon and the tooltip "Delete", for a detail page header.
 *
 * @param {Object} props
 * @param {(event: Object) => void} props.onClick
 * @param {boolean} [props.disabled]
 */
export const DeleteButton = ({ onClick, disabled = false }) => (
	<Button
		label="Delete"
		icon="pi pi-trash"
		tooltip="Delete"
		className="p-button-text p-button-danger"
		disabled={disabled}
		onClick={onClick}
	/>
);
