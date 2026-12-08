import { FitTextHeading } from './FitTextHeading';
import { getIdentifier, labelWithIdentifier, sanitizeFormattingHtml } from '../utils/utils';

/**
 * A detail page's heading: the entity type with the entity's label and identifier, or "<entity type> Detail
 * Page" while the entity has no identifier.
 *
 * @param {Object} props
 * @param {string} props.entityType - the entity's type as shown in the heading, e.g. "Allele"
 * @param {Object} props.entity - the entity the page shows
 * @param {string} [props.label] - the entity's symbol or name, as HTML
 * @param {string} [props.identifier] - overrides the identifier shown in parentheses instead of
 *   the one `getIdentifier(entity)` would resolve (e.g. an external id more meaningful to a
 *   curator than the entity's own curie)
 */
export const DetailPageHeading = ({ entityType, entity, label, identifier }) => {
	const entityIdentifier = identifier ?? getIdentifier(entity);

	const safeEntityType = sanitizeFormattingHtml(entityType);
	const headingHtml = entityIdentifier
		? `${safeEntityType}: ${labelWithIdentifier(label, entityIdentifier)}`
		: `${safeEntityType} Detail Page`;

	return <FitTextHeading html={headingHtml} />;
};
