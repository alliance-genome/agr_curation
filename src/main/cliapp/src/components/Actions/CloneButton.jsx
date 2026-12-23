import { Button } from 'primereact/button';
import { CloneIcon } from './CloneIcon';

/**
 * A green text "Clone" button, with the copy-plus icon and the tooltip "Clone", for a detail page header.
 *
 * @param {Object} props
 * @param {(event: Object) => void} props.onClick
 * @param {boolean} [props.disabled]
 */
export const CloneButton = ({ onClick, disabled = false }) => (
	<Button
		label="Clone"
		icon={CloneIcon}
		tooltip="Clone"
		className="p-button-text p-button-success"
		disabled={disabled}
		onClick={onClick}
	/>
);
