import { useHref } from 'react-router-dom';
import { NewButton } from '../../components/Actions/NewButton';

/**
 * Opens the STR create form in a new tab, so an STR part way through being edited is not navigated away from.
 *
 * @param {Object} props
 * @param {boolean} [props.disabled=false] - true while the table it sits above is in edit mode
 * @returns {JSX.Element}
 */
export const NewStrButton = ({ disabled = false }) => {
	// Resolved through the router so the hash and any basename are applied.
	const createStrHref = useHref('/sequencetargetingreagent/create');

	return <NewButton label="New STR" disabled={disabled} onClick={() => window.open(createStrHref, '_blank')} />;
};
