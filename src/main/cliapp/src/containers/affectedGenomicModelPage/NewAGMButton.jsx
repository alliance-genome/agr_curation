import { useHref } from 'react-router-dom';
import { CloneButton } from '../../components/Actions/CloneButton';
import { NewButton } from '../../components/Actions/NewButton';

/**
 * A function that opens the AGM create form in a new tab.
 *
 * @returns {(sourceIdentifier?: string) => void} opens the form, pre-filled from the AGM with this
 *   identifier when one is given
 */
export const useOpenAGMCreatePage = () => {
	// resolved through the router so the hash and any basename are applied
	const createAGMHref = useHref('/agm/create');

	return (sourceIdentifier) => {
		const href = sourceIdentifier ? `${createAGMHref}?from=${encodeURIComponent(sourceIdentifier)}` : createAGMHref;
		window.open(href, '_blank');
	};
};

/**
 * Opens the AGM create form in a new tab, so an AGM part way through being edited is not
 * navigated away from.
 *
 * @param {Object} props
 * @param {boolean} [props.disabled] - true while the table it sits above is in edit mode
 */
export const NewAGMButton = ({ disabled = false }) => {
	const openAGMCreatePage = useOpenAGMCreatePage();

	return <NewButton label="New AGM" disabled={disabled} onClick={() => openAGMCreatePage()} />;
};

/**
 * Opens the AGM create form in a new tab, pre-filled from an existing AGM.
 *
 * @param {Object} props
 * @param {string} props.sourceIdentifier - identifier of the AGM to copy
 * @param {boolean} [props.disabled] - true while there is no AGM to copy
 */
export const CopyAGMButton = ({ sourceIdentifier, disabled = false }) => {
	const openAGMCreatePage = useOpenAGMCreatePage();

	return <CloneButton disabled={disabled || !sourceIdentifier} onClick={() => openAGMCreatePage(sourceIdentifier)} />;
};
