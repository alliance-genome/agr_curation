import { Button } from 'primereact/button';

/**
 * A green button with a plus icon that starts a new entity or row, such as "New Gene" above a table or
 * "New Synonym" in a pop-up.
 *
 * @param {Object} props
 * @param {string} props.label - the button text, such as "New Gene"
 * @param {(event: Object) => void} props.onClick
 * @param {boolean} [props.disabled]
 * @param {string} [props.className] - classes added to the button's own, such as spacing
 */
export const NewButton = ({ label, onClick, disabled = false, className }) => (
	<Button
		label={label}
		icon="pi pi-plus"
		className={`p-button-success ${className ?? ''}`}
		disabled={disabled}
		onClick={onClick}
	/>
);
