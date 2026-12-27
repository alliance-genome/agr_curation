import { addDataKey, sameRowsBy } from './rows';

/**
 * A registry entry for one of an entity's lists of plain strings, such as a reagent's synonyms or secondary IDs. The
 * API holds each value as a string, and the table holds each as a row of its own, with the value under `rowField`.
 *
 * @param {Object} options
 * @param {string} options.path the list's path segment under the entity
 * @param {string} options.label what the rows are, for messages
 * @param {string} options.errorField the field the API keys the rows' errors under
 * @param {string} options.rowField the row field holding the value, the field the section's table edits
 * @returns {Object} the entry's `path`, `label`, `errorField`, `prepare`, `strip`, `isSame` and `buildCopies`
 */
export const plainStringList = ({ path, label, errorField, rowField }) => {
	const prepare = (values) =>
		(values ?? []).map((value) => {
			const row = { [rowField]: value };
			addDataKey(row);
			return row;
		});

	return {
		path,
		label,
		errorField,
		prepare,
		strip: (row) => row[rowField],
		isSame: sameRowsBy((row) => row[rowField] || ''),
		// The rows a list holds as the API returns them, strings, or as the table holds them.
		buildCopies: (rows) => prepare((rows ?? []).map((row) => (typeof row === 'string' ? row : row[rowField]))),
	};
};
