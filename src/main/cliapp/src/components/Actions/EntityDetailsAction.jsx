import { Link } from 'react-router-dom';
import { Tooltip } from 'primereact/tooltip';
import { encodeIdentifier } from '../../utils/utils';

/**
 * A CSS class naming the row's tooltip target.
 *
 * The class is built from the identifier, which is whatever the entity carries: a curie, a
 * primary external id, or a MOD internal id, which for a variant is an MD5 hash. A class
 * cannot start with a digit and cannot hold a colon, and an invalid one makes the
 * querySelectorAll Tooltip runs on it throw, so the identifier is prefixed and everything
 * outside the safe set is replaced.
 *
 * @param {string} identifier
 * @returns {string} a valid CSS class
 */
const toTooltipClass = (identifier) => `entity-details-${identifier.replace(/[^a-zA-Z0-9_-]/g, '-')}`;

/**
 * A blue info icon, with the tooltip "Open Details", that opens an entity's detail page in a new tab.
 *
 * @param {Object} props
 * @param {string} props.endpoint - the detail page's route, such as `allele`
 * @param {string} [props.identifier] - the entity's identifier; nothing is shown without one
 * @param {boolean} [props.disabled] - shows the icon muted and ignores clicks
 */
export const EntityDetailsAction = ({ endpoint, identifier, disabled }) => {
	const disabledClasses = disabled ? 'pointer-events-none opacity-50' : '';

	if (!identifier) return null;

	const tooltipClass = toTooltipClass(identifier);

	return (
		<>
			<Link
				to={`/${endpoint}/${encodeIdentifier(identifier)}`}
				target="_blank"
				className={`${tooltipClass} p-button p-button-text p-button-info p-0 text-base ${disabledClasses}`}
				aria-label="Open details"
			>
				<i className="pi pi-info-circle"></i>
			</Link>
			<Tooltip target={`.${tooltipClass}`} content={'Open Details'} />
		</>
	);
};
