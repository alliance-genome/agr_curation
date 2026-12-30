import { useHref } from 'react-router-dom';

/**
 * A function that opens an entity's create form in a new tab, so an entity part way through being edited is not
 * navigated away from.
 *
 * @param {string} createRoute - route of the create page, such as "/gene/create"
 * @returns {(sourceIdentifier?: string) => void} opens the form, filled in from the entity with this identifier when
 *   one is given
 */
export const useOpenCreatePage = (createRoute) => {
	// Resolved through the router so the hash and any basename are applied.
	const createHref = useHref(createRoute);

	return (sourceIdentifier) => {
		const href = sourceIdentifier ? `${createHref}?from=${encodeURIComponent(sourceIdentifier)}` : createHref;
		window.open(href, '_blank');
	};
};
