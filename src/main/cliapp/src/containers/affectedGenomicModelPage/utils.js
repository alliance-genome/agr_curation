import { copyRow, copyRows } from '../../utils/copyRows';
import { getPendingFields, nameSlotAnnotationValue } from '../../utils/pendingFields';
import { strLabel } from '../../components/Editors/autocomplete/sequenceTargetingReagent/utils';

// The value each of the AGM's single-value fields and its name is compared by, with an unset value read as none.
const AGM_FIELD_VALUES = {
	agmFullName: (agm) => nameSlotAnnotationValue(agm?.agmFullName),
	subtype: (agm) => agm?.subtype?.name ?? null,
	taxon: (agm) => agm?.taxon?.curie || null,
	internal: (agm) => agm?.internal ?? null,
	obsolete: (agm) => agm?.obsolete ?? null,
};

/**
 * The AGM's single-value fields and name whose value on the form differs from the AGM as last saved.
 *
 * @param {Object} agm the AGM as the form holds it
 * @param {Object} [savedAgm] the AGM as the API last returned it
 * @returns {Set<string>} the pending fields' names, none while there is no saved AGM
 */
export const getPendingAgmFields = (agm, savedAgm) => getPendingFields(agm, savedAgm, AGM_FIELD_VALUES);

export const addDataKey = (entity) => {
	entity.dataKey = crypto.randomUUID();
};

/**
 * An AGM - STR association as one line of text: its relation, then its STR's name and identifier.
 *
 * @param {Object} association an AGM - STR association
 * @returns {string} e.g. "contains morpholino-1 (ZFIN:ZDB-MRPHLNO-1)"; the parts the association lacks are left out
 */
export const strAssociationText = (association) =>
	[association?.relation?.name, strLabel(association?.agmSequenceTargetingReagentAssociationObject)]
		.filter(Boolean)
		.join(' ');

/**
 * A new AGM carrying the fields of a stored one that the create form edits, for the create page
 * to start from.
 *
 * Left behind: everything that identifies the stored AGM (its ids, and its secondary IDs, which name
 * it alone), and its data provider, cross references, STR associations and audit fields, which the
 * create form does not edit. Each copied row loses its own id and audit fields, so it is created
 * afresh.
 *
 * @param {Object} agm an AGM as the detail endpoint returns it
 * @returns {Object} an AGM without an id, not obsolete, carrying only the fields the create form edits
 */
export const buildAgmCopy = (agm) => {
	return {
		type: 'AffectedGenomicModel',
		taxon: structuredClone(agm.taxon) ?? { curie: '' },
		subtype: structuredClone(agm.subtype) ?? null,
		internal: agm.internal ?? false,
		obsolete: false,
		agmFullName: copyRow(agm.agmFullName),
		agmSynonyms: copyRows(agm.agmSynonyms),
	};
};

export const processErrors = (data, dispatch, agm) => {
	const errorMap = data?.supplementalData?.errorMap;
	const errorMessages = data?.errorMessages;

	// Dispatched before the row level messages, which are keyed off the agm and can fail on an
	// unexpected shape. These are the only messages some fields carry, so they go out first.
	dispatch({
		type: 'UPDATE_ERROR_MESSAGES',
		errorMessages: errorMessages || {},
	});

	processErrorMap(errorMap, dispatch, agm);
};

export const processErrorMap = (errorMap, dispatch, agm) => {
	if (!errorMap) return;

	Object.keys(errorMap).forEach((entityType) => {
		const tableErrors = errorMap[entityType];
		const table = agm[entityType];
		// Only an error map keyed by row or by field can be attached to a row. A plain string, or
		// an entity the agm does not carry, stays in the flat error messages.
		if (!table || typeof table !== 'object' || !tableErrors || typeof tableErrors !== 'object') {
			return;
		}
		processTableErrors(tableErrors, dispatch, entityType, table);
	});
};

export const processTableErrors = (tableErrors, dispatch, entityType, table) => {
	let errors = {};
	Object.keys(tableErrors).forEach((index) => {
		let row = Array.isArray(table) ? table[index] : table;
		let rowErrors = Array.isArray(table) ? tableErrors[index] : tableErrors;
		if (!row) return;
		errors[row.dataKey] = {};
		Object.keys(rowErrors).forEach((field) => {
			errors[row.dataKey][field] = {
				severity: 'error',
				message: rowErrors[field],
			};
		});
	});
	dispatch({ type: 'UPDATE_TABLE_ERROR_MESSAGES', entityType: entityType, errorMessages: errors });
};
