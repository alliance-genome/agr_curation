import { addDataKey, sameRowsBy } from './rows';
import { copyRow } from './copyRows';

/** The field each row keeps the text its object column filters and sorts on. */
export const OBJECT_SEARCH_TEXT_FIELD = 'objectSearchText';

const DUPLICATE_MESSAGE = 'Duplicate entries found';
const TYPED_OBJECT_MESSAGE = 'Select from the autosuggest';

/**
 * @typedef {Object} AssociationRowsConfig
 * @property {string} objectField the association's field holding the entity picked on each row, such as an AGM STR
 *   association's STR
 * @property {string} subjectField the association's field holding the entity whose list it is, which the API assigns
 *   and so is never sent
 * @property {(object: Object|null) => string} searchText the text the object column filters and sorts on, for a
 *   picked entity or one typed but not picked
 * @property {(association: Object) => Array} [comparedValues] the row's other curator-editable values, compared as
 *   well as its id, relation and object to tell whether a list changed
 */

/**
 * @typedef {Object} AssociationRows
 * @property {(associations?: Object[]) => Object[]} prepare copies ready for a section's table, each with its own
 *   `dataKey` and the text its object column filters on; the argument is not modified
 * @property {(association: Object) => Object} strip a row as the list endpoint takes it, without the fields the
 *   table keeps for itself and without the subject, which the API assigns
 * @property {(associations: Object[], otherAssociations: Object[]) => boolean} isSame whether two lists hold the
 *   same rows, row by row
 * @property {(associations?: Object[]) => Object[]} buildCopies copies for a new entity, each without its id, audit
 *   fields and subject, so it is created afresh, ready for the table
 * @property {(associations: Object[]) => string[]} findDuplicates the `dataKey` of each row that repeats another
 *   row's relation and object
 * @property {(associations: Object[], errorMessages: Object) => Object|null} markUnsavableRows the rows' errors
 *   with the rows the section refuses to save marked, or null when there are none
 */

/**
 * The row handling of a list of associations edited in a detail or create page section, where each row names a
 * relation and an entity picked from an autosuggest. An entity typed but not picked is held as an object without an
 * id, its text under `primaryExternalId`, the field the autosuggest writes typed text to.
 *
 * @param {AssociationRowsConfig} config
 * @returns {AssociationRows}
 */
export const associationRows = ({ objectField, subjectField, searchText, comparedValues = () => [] }) => {
	const prepare = (associations) =>
		(associations ?? []).map((association) => {
			const row = { ...association, [OBJECT_SEARCH_TEXT_FIELD]: searchText(association[objectField]) };
			addDataKey(row);
			return row;
		});

	const withoutTableFields = (association) => {
		/* eslint-disable-next-line no-unused-vars */
		const { dataKey, [OBJECT_SEARCH_TEXT_FIELD]: objectSearchText, [subjectField]: subject, ...rest } = association;
		return rest;
	};

	// A typed object has no id, so it compares unequal to every picked one.
	const objectValue = (object) => object?.id ?? (object ? `typed:${object.primaryExternalId}` : null);

	const rowValue = (association) =>
		JSON.stringify([
			association.id ?? null,
			association.relation?.name ?? null,
			objectValue(association[objectField]),
			...comparedValues(association),
		]);

	/*
	 * Stored rows are taken ahead of new ones, so when a new row repeats a stored one, the new row is the one returned.
	 * Rows without a relation or a picked object are left out.
	 */
	const findDuplicates = (associations) => {
		const complete = associations.filter((association) => association.relation?.name && association[objectField]?.id);
		const storedFirst = [
			...complete.filter((association) => association.id),
			...complete.filter((association) => !association.id),
		];
		const seen = new Set();
		const duplicates = [];
		storedFirst.forEach((association) => {
			const identity = `${association.relation.name}|${association[objectField].id}`;
			if (seen.has(identity)) duplicates.push(association.dataKey);
			seen.add(identity);
		});
		return duplicates;
	};

	/*
	 * A row whose object was typed but not picked cannot be matched by the API, and the API marks the later of two
	 * repeating rows, so the section marks them itself to keep the mark on a new row added above a stored one.
	 */
	const markUnsavableRows = (associations, errorMessages) => {
		const typedKeys = associations
			.filter((association) => association[objectField] && !association[objectField].id)
			.map((association) => association.dataKey);
		const duplicateKeys = findDuplicates(associations);
		if (typedKeys.length === 0 && duplicateKeys.length === 0) return null;

		const marked = structuredClone(errorMessages);
		const mark = (dataKey, message) => {
			marked[dataKey] = { ...marked[dataKey], [objectField]: { message, severity: 'error' } };
		};
		typedKeys.forEach((dataKey) => mark(dataKey, TYPED_OBJECT_MESSAGE));
		duplicateKeys.forEach((dataKey) => mark(dataKey, DUPLICATE_MESSAGE));
		return marked;
	};

	return {
		prepare,
		strip: withoutTableFields,
		isSame: sameRowsBy(rowValue),
		buildCopies: (associations) =>
			prepare((associations ?? []).map((association) => withoutTableFields(copyRow(association)))),
		findDuplicates,
		markUnsavableRows,
	};
};
