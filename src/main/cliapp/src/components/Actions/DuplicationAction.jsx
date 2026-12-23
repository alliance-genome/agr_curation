import { Button } from 'primereact/button';
import { CloneIcon } from './CloneIcon';

/**
 * A green clone button, with the tooltip "Clone", that starts a new entity from a table row.
 *
 * @param {Object} props
 * @param {Object} props.props - the row, passed to `handleDuplication`
 * @param {(row: Object) => void} props.handleDuplication
 * @param {boolean} [props.disabled]
 */
export const DuplicationAction = ({ props, handleDuplication, disabled }) => {
	return (
		<Button
			icon={CloneIcon}
			aria-label="Clone row"
			tooltip="Clone"
			disabled={disabled}
			className="p-button-text p-button-success p-0 text-base"
			onClick={() => handleDuplication(props)}
		/>
	);
};
