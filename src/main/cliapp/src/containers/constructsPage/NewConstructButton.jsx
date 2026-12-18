import { NewButton } from '../../components/Actions/NewButton';
import { useHref } from 'react-router-dom';

/**
 * Opens the construct create form in a new tab (SCRUM-6387), so a construct part way through being edited is not
 * navigated away from.
 *
 * @param {Object} props
 * @param {boolean} [props.disabled] - true while the table it sits above is in edit mode
 * @param {string} [props.className] - the button style of the header it sits in
 */
export const NewConstructButton = ({ disabled = false, className }) => {
	// resolved through the router so the hash and any basename are applied
	const createConstructHref = useHref('/construct/create');

	return (
		<NewButton
			label="New Construct"
			className={className}
			disabled={disabled}
			onClick={() => window.open(createConstructHref, '_blank')}
		/>
	);
};
