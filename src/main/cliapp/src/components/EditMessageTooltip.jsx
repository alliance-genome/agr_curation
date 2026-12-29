import React from 'react';
import { Tooltip } from 'primereact/tooltip';

/**
 * An icon whose tooltip says when an edit made in a pop-up is saved.
 *
 * @param {Object} props
 * @param {string} [props.object] - what has to be saved for the edit to be stored
 * @param {string} [props.message] - the tooltip, for a pop-up that is not saved with its row
 * @returns {JSX.Element}
 */
export const EditMessageTooltip = ({
	object = 'annotation',
	message = `Edits made to this field will only be saved to the database once the entire ${object} is saved.`,
}) => {
	return (
		<>
			<Tooltip target=".exclamation-icon" style={{ width: '250px', maxWidth: '250px' }} />
			<span className="exclamation-icon" data-pr-tooltip={message}>
				<i className="pi pi-exclamation-circle" style={{ fontSize: '1em' }}></i>
			</span>
		</>
	);
};
