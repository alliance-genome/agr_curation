import { Button } from 'primereact/button';

/**
 * A green text button, with no background, that adds a row to a form table or pop-up, such as "Add Synonym".
 *
 * @param {Object} props
 * @param {string} props.label - the button text, such as "Add Synonym"
 * @param {(event: Object) => void} props.onClick
 * @param {boolean} [props.disabled]
 * @param {string} [props.className] - classes added to the button's own, such as its width
 */
export const AddButton = ({ label, onClick, disabled = false, className }) => (
	<Button
		label={label}
		className={`p-button-text p-button-success ${className ?? ''}`}
		disabled={disabled}
		onClick={onClick}
	/>
);
