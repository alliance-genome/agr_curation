import { useHref } from 'react-router-dom';
import { CloneButton } from '../../components/Actions/CloneButton';
import { NewButton } from '../../components/Actions/NewButton';

/**
 * A function that opens the STR create form in a new tab, so an STR part way through being edited is not navigated
 * away from.
 *
 * @returns {(sourceIdentifier?: string) => void} opens the form, filled in from the STR with this identifier when one
 *   is given
 */
export const useOpenStrCreatePage = () => {
	// Resolved through the router so the hash and any basename are applied.
	const createStrHref = useHref('/sequencetargetingreagent/create');

	return (sourceIdentifier) => {
		const href = sourceIdentifier ? `${createStrHref}?from=${encodeURIComponent(sourceIdentifier)}` : createStrHref;
		window.open(href, '_blank');
	};
};

/**
 * Opens the empty STR create form in a new tab.
 *
 * @param {Object} props
 * @param {boolean} [props.disabled=false] - true while the table it sits above is in edit mode
 * @returns {JSX.Element}
 */
export const NewStrButton = ({ disabled = false }) => {
	const openStrCreatePage = useOpenStrCreatePage();

	return <NewButton label="New STR" disabled={disabled} onClick={() => openStrCreatePage()} />;
};

/**
 * Opens the STR create form in a new tab, filled in from an existing STR.
 *
 * @param {Object} props
 * @param {string} [props.sourceIdentifier] - identifier of the STR to copy; the button is disabled without one
 * @returns {JSX.Element}
 */
export const CopyStrButton = ({ sourceIdentifier }) => {
	const openStrCreatePage = useOpenStrCreatePage();

	return <CloneButton disabled={!sourceIdentifier} onClick={() => openStrCreatePage(sourceIdentifier)} />;
};
