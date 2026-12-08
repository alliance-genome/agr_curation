import { getIdentifier } from '../../utils/utils';
import { getPendingFields, nameSlotAnnotationValue } from '../../utils/pendingFields';
import { buildEmptyNameSlotAnnotation } from '../../utils/rows';
import { copyRow } from '../../utils/copyRows';

// The value each of the construct's single-value fields and single-object sections is compared by, with an unset
// value read as none.
const CONSTRUCT_FIELD_VALUES = {
	constructSymbol: (construct) => nameSlotAnnotationValue(construct?.constructSymbol),
	constructFullName: (construct) => nameSlotAnnotationValue(construct?.constructFullName),
	placeholder: (construct) => construct?.placeholder ?? null,
	internal: (construct) => construct?.internal ?? null,
	obsolete: (construct) => construct?.obsolete ?? null,
};

/**
 * The construct's single-value fields and single-object sections whose value on the form differs from the construct
 * as last saved.
 *
 * @param {Object} construct the construct as the form holds it
 * @param {Object} [savedConstruct] the construct as the API last returned it
 * @returns {Set<string>} the pending fields' names, none while there is no saved construct
 */
export const getPendingConstructFields = (construct, savedConstruct) =>
	getPendingFields(construct, savedConstruct, CONSTRUCT_FIELD_VALUES);

/**
 * The construct a create form starts from, and returns to on Clear: every construct carries a symbol, so it starts
 * with an empty one open for editing instead of offering a button to add it.
 *
 * @returns {Object} a fresh construct, not yet saved
 */
export const buildNewConstruct = () => ({
	type: 'Construct',
	constructSymbol: buildEmptyNameSlotAnnotation(),
	placeholder: false,
	internal: false,
	obsolete: false,
});

/**
 * The construct as POST /construct takes it: as the detail save sends it, with the `type` Reagent's polymorphic
 * deserialization reads to build a new construct. Its lists are written through their own sub-resources once it
 * exists. The data provider is left to the API, which gives a new construct the curator's MOD.
 *
 * @param {Object} construct the construct as the create form holds it
 * @returns {Object} a copy to send; the argument is not modified
 */
export const buildConstructCreatePayload = (construct) => ({ ...construct, type: 'Construct' });

/**
 * A new construct carrying the fields of a stored one that the create form edits, for Save & Add Another to start
 * the next construct from.
 *
 * Left behind: the stored construct's own ids, its data provider and audit fields, and the value of any field whose
 * section is hidden, so nothing the curator cannot see is saved. Each copied name loses its own id and audit fields,
 * so it is created afresh. The lists in CONSTRUCT_SUB_RESOURCES are copied separately.
 *
 * @param {Object} construct a construct as the API returns it
 * @param {(fieldName: string) => boolean} isVisible whether the form shows a field's section
 * @returns {Object} a construct without an id, not obsolete
 */
export const buildConstructCopy = (construct, isVisible) => ({
	...buildNewConstruct(),
	placeholder: isVisible('Placeholder') ? construct.placeholder ?? false : false,
	internal: isVisible('Internal') ? construct.internal ?? false : false,
	constructSymbol: copyRow(construct.constructSymbol) ?? buildEmptyNameSlotAnnotation(),
	constructFullName: isVisible('Name') ? copyRow(construct.constructFullName) : null,
});

// The cassette's symbol, or its identifier when it has none: the text of the Cassettes column.
export const cassetteLabel = (cassette) => cassette?.cassetteSymbol?.displayText || getIdentifier(cassette) || '';

export const cassetteDisplayValue = (cassette) => {
	const symbol = cassette?.cassetteSymbol?.displayText;
	const identifier = getIdentifier(cassette) || '';
	return symbol && symbol !== identifier ? `${symbol} (${identifier})` : identifier;
};

// Restricts a cassette search to the cassettes of the given construct cassette associations.
export const constructCassettesFilter = (constructCassetteAssociations) => {
	const ids = [
		...new Set(
			(constructCassetteAssociations || [])
				.map((association) => association?.constructCassetteAssociationObject?.id)
				.filter(Boolean)
		),
	];
	return ids.length > 0
		? { constructCassettesFilter: { id: { queryString: ids.join(' '), tokenOperator: 'OR' } } }
		: null;
};

// Text typed in the cassette autosuggest without picking a suggestion is kept as a cassette with no id, so a save
// reports it on its row as not valid rather than failing to read the whole list.
export const asTypedCassette = (value) => (value && !value.id ? { ...value, type: 'Cassette' } : value);
