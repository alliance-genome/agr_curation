import { associationRows } from '../../../utils/associationRows';
import { strLabel } from '../../../components/Editors/autocomplete/sequenceTargetingReagent/utils';

/**
 * The text the section's STR column filters and sorts on: the STR's name and identifier, or the text typed for one not
 * yet picked.
 *
 * @param {Object} [str] the association's STR
 * @returns {string}
 */
export const strSearchText = (str) => (str?.id ? strLabel(str) : str?.primaryExternalId ?? '');

/*
 * An AGM's STR associations: one per relation and STR, compared by id, relation, STR, internal and obsolete. The API
 * assigns each association's AGM.
 */
const strAssociationRows = associationRows({
	objectField: 'agmSequenceTargetingReagentAssociationObject',
	subjectField: 'agmAssociationSubject',
	searchText: strSearchText,
	comparedValues: (association) => [Boolean(association.internal), Boolean(association.obsolete)],
});

/**
 * Readies STR associations for the section's table: each gets its own `dataKey` and the text its STR column filters
 * on.
 *
 * @param {Object[]} [associations] STR associations as the API returns them
 * @returns {Object[]} copies ready for the table; the argument is not modified
 */
export const prepareStrAssociations = strAssociationRows.prepare;

/**
 * An STR association as the list endpoint takes it, without the fields the table keeps for itself and without its
 * AGM, which the API assigns.
 *
 * @param {Object} association
 * @returns {Object} a copy
 */
export const stripStrAssociation = strAssociationRows.strip;

/**
 * Whether two lists hold the same STR associations, row by row: the same association with the same relation, STR,
 * internal and obsolete.
 *
 * @param {Object[]} associations
 * @param {Object[]} otherAssociations
 * @returns {boolean}
 */
export const haveSameStrAssociations = strAssociationRows.isSame;

/**
 * Copies of an AGM's STR associations for a new AGM. Each copy loses its id and audit fields, so it is created afresh,
 * and its AGM, which the API assigns to the new one.
 *
 * @param {Object[]} [associations] STR associations as the API returns them or as the table holds them
 * @returns {Object[]} rows ready for the table, each with its own `dataKey`
 */
export const buildStrAssociationCopies = strAssociationRows.buildCopies;

/**
 * The rows that repeat another row's relation and STR, the pair the API allows once per AGM. When a new row repeats a
 * stored one, the new row is the one returned. Rows without a relation or a picked STR are left out.
 *
 * @param {Object[]} associations rows, each with its own `dataKey`
 * @returns {string[]} the `dataKey` of each repeating row
 */
export const findDuplicateStrAssociations = strAssociationRows.findDuplicates;

/**
 * Marks the rows the section refuses to save: a row whose STR was typed but not picked from the autosuggest, and a row
 * that repeats another row's relation and STR.
 *
 * @param {Object[]} associations the section's rows
 * @param {Object} errorMessages the rows' errors, keyed by `dataKey`
 * @returns {Object|null} the errors with those rows marked, or null when there are none
 */
export const markUnsavableStrAssociations = strAssociationRows.markUnsavableRows;
