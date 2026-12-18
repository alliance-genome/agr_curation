import { addDataKey, sameRowsBy } from '../../../utils/rows';
import { copyRow } from '../../../utils/copyRows';
import { strLabel } from '../../../components/Editors/autocomplete/sequenceTargetingReagent/utils';

const OBJECT_FIELD = 'agmSequenceTargetingReagentAssociationObject';

/**
 * The text the section's STR column filters and sorts on: the STR's name and identifier, or the text typed for one not
 * yet picked.
 *
 * @param {Object} [str] the association's STR
 * @returns {string}
 */
export const strSearchText = (str) => (str?.id ? strLabel(str) : str?.primaryExternalId ?? '');

/**
 * Readies STR associations for the section's table: each gets its own `dataKey` and the text its STR column filters
 * on.
 *
 * @param {Object[]} [associations] STR associations as the API returns them
 * @returns {Object[]} copies ready for the table; the argument is not modified
 */
export const prepareStrAssociations = (associations) =>
	(associations ?? []).map((association) => {
		const row = { ...association, strSearchFilter: strSearchText(association[OBJECT_FIELD]) };
		addDataKey(row);
		return row;
	});

/**
 * An STR association as the list endpoint takes it, without the fields the table keeps for itself. The API assigns
 * each association's AGM, so none is sent.
 *
 * @param {Object} association
 * @returns {Object} a copy without `dataKey`, `strSearchFilter` or `agmAssociationSubject`
 */
export const stripStrAssociation = (association) => {
	/* eslint-disable-next-line no-unused-vars */
	const { dataKey, strSearchFilter, agmAssociationSubject, ...rest } = association;
	return rest;
};

// An STR association's curator-editable fields, as a string to compare by. A typed STR has no id, so it compares
// unequal to every picked one.
const strAssociationValue = (association) =>
	JSON.stringify([
		association.id ?? null,
		association.relation?.name ?? null,
		association[OBJECT_FIELD]?.id ??
			(association[OBJECT_FIELD] ? `typed:${association[OBJECT_FIELD].primaryExternalId}` : null),
		Boolean(association.internal),
		Boolean(association.obsolete),
	]);

/**
 * Whether two lists hold the same STR associations, row by row: the same association with the same relation, STR,
 * internal and obsolete.
 *
 * @param {Object[]} associations
 * @param {Object[]} otherAssociations
 * @returns {boolean}
 */
export const haveSameStrAssociations = sameRowsBy(strAssociationValue);

/**
 * Copies of an AGM's STR associations for a new AGM. Each copy loses its id and audit fields, so it is created afresh,
 * and its AGM, which the API assigns to the new one.
 *
 * @param {Object[]} [associations] STR associations as the API returns them or as the table holds them
 * @returns {Object[]} rows ready for the table, each with its own `dataKey`
 */
export const buildStrAssociationCopies = (associations) =>
	prepareStrAssociations(
		(associations ?? []).map((association) => {
			/* eslint-disable-next-line no-unused-vars */
			const { dataKey, strSearchFilter, agmAssociationSubject, ...copy } = copyRow(association);
			return copy;
		})
	);

/**
 * The rows that repeat another row's relation and STR, the pair the API allows once per AGM. Stored rows are taken
 * ahead of new ones, so when a new row repeats a stored one, the new row is the one returned. Rows without a relation
 * or a picked STR are left out.
 *
 * @param {Object[]} associations rows, each with its own `dataKey`
 * @returns {string[]} the `dataKey` of each repeating row
 */
export const findDuplicateStrAssociations = (associations) => {
	const complete = associations.filter((association) => association.relation?.name && association[OBJECT_FIELD]?.id);
	const storedFirst = [
		...complete.filter((association) => association.id),
		...complete.filter((association) => !association.id),
	];
	const seen = new Set();
	const duplicates = [];
	storedFirst.forEach((association) => {
		const identity = `${association.relation.name}|${association[OBJECT_FIELD].id}`;
		if (seen.has(identity)) duplicates.push(association.dataKey);
		seen.add(identity);
	});
	return duplicates;
};

/**
 * Marks the rows the section refuses to save: a row whose STR was typed but not picked from the autosuggest, which the
 * API cannot match to an STR, and a row that repeats another row's relation and STR, as `findDuplicateStrAssociations`
 * finds them. The API marks the later of two such rows, so the section marks them itself to keep the mark on a new
 * row added above a stored one.
 *
 * @param {Object[]} associations the section's rows
 * @param {Object} errorMessages the rows' errors, keyed by `dataKey`
 * @returns {Object|null} the errors with those rows marked, or null when there are none
 */
export const markUnsavableStrAssociations = (associations, errorMessages) => {
	const typedKeys = associations
		.filter((association) => association[OBJECT_FIELD] && !association[OBJECT_FIELD].id)
		.map((association) => association.dataKey);
	const duplicateKeys = findDuplicateStrAssociations(associations);
	if (typedKeys.length === 0 && duplicateKeys.length === 0) return null;

	const marked = structuredClone(errorMessages);
	const mark = (dataKey, message) => {
		marked[dataKey] = { ...marked[dataKey], [OBJECT_FIELD]: { message, severity: 'error' } };
	};
	typedKeys.forEach((dataKey) => mark(dataKey, 'Select from the autosuggest'));
	duplicateKeys.forEach((dataKey) => mark(dataKey, 'Duplicate entries found'));
	return marked;
};
