import { Button } from 'primereact/button';

/**
 * A red trash can button, with the tooltip "Delete", that deletes a row.
 *
 * @param {Object} props
 * @param {boolean} [props.disabled]
 * @param {(event: Object, id: *) => void} props.deletionHandler - called with the click event and `id`
 * @param {*} props.id - the key of the row to delete
 * @param {string} [props.className] - classes added to the button's own
 */
export const DeleteAction = ({ disabled, deletionHandler, id, className }) => {
	return (
		<Button
			icon="pi pi-trash"
			className={`p-button-text p-button-danger ${className ?? ''}`}
			aria-label="Delete row"
			tooltip="Delete"
			disabled={disabled}
			onClick={(event) => deletionHandler(event, id)}
		/>
	);
};
