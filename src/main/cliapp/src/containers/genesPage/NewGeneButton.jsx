import { useHref } from 'react-router-dom';
import { CloneButton } from '../../components/Actions/CloneButton';
import { NewButton } from '../../components/Actions/NewButton';

/**
 * A function that opens the gene create form in a new tab.
 *
 * @returns {(sourceIdentifier?: string) => void} opens the form, filled with a copy of the gene with this identifier
 *   when one is given
 */
export const useOpenGeneCreatePage = () => {
	// resolved through the router so the hash and any basename are applied
	const createGeneHref = useHref('/gene/create');

	return (sourceIdentifier) => {
		const href = sourceIdentifier ? `${createGeneHref}?from=${encodeURIComponent(sourceIdentifier)}` : createGeneHref;
		window.open(href, '_blank');
	};
};

/**
 * Opens the gene create form in a new tab, so a gene part way through being edited is not navigated away from.
 *
 * @param {Object} props
 * @param {boolean} [props.disabled] - true while the table it sits above is in edit mode
 */
export const NewGeneButton = ({ disabled = false }) => {
	const openGeneCreatePage = useOpenGeneCreatePage();

	return <NewButton label="New Gene" disabled={disabled} onClick={() => openGeneCreatePage()} />;
};

/**
 * Opens the gene create form in a new tab, filled with a copy of an existing gene.
 *
 * @param {Object} props
 * @param {string} props.sourceIdentifier - identifier of the gene to copy
 * @param {boolean} [props.disabled] - true while there is no gene to copy
 */
export const CopyGeneButton = ({ sourceIdentifier, disabled = false }) => {
	const openGeneCreatePage = useOpenGeneCreatePage();

	return <CloneButton disabled={disabled || !sourceIdentifier} onClick={() => openGeneCreatePage(sourceIdentifier)} />;
};
