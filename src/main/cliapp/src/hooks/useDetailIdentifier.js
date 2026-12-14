import { useLocation, useParams } from 'react-router-dom';

/**
 * The identifier in a detail page's route. An identifier pasted into the address bar with a raw '#'
 * reaches the router split at that character, the rest landing in the location's hash; the rest is
 * joined back on, decoded as the router decodes the path.
 *
 * @returns {string} the identifier
 */
export const useDetailIdentifier = () => {
	const { identifier } = useParams();
	const { hash } = useLocation();
	if (!hash) return identifier;
	try {
		return identifier + decodeURIComponent(hash);
	} catch {
		return identifier + hash;
	}
};
