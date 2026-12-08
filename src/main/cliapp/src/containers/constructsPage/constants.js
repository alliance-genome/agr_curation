import { slotAnnotationList, synonymFields } from '../../utils/slotAnnotations';
import { addDataKey, sameRowsBy } from '../../utils/rows';
import { copyRow } from '../../utils/copyRows';
import {
	buildRelatedNoteCopies,
	haveSameRelatedNotes,
	prepareRelatedNotes,
	stripRelatedNote,
} from '../../components/relatedNotes/utils';
import { haveSameReferences, prepareReferences, stripReference } from '../allelesPage/referencesTable/utils';

/**
 * A construct's secondary IDs as table rows: they are plain strings on the construct, so each gets a row of its own
 * holding it as `secondaryId`.
 *
 * @param {string[]} [secondaryIds] secondary IDs as the API returns them
 * @returns {Object[]} rows ready for the table
 */
export const prepareSecondaryIdentifiers = (secondaryIds) =>
	(secondaryIds ?? []).map((secondaryId) => {
		const row = { secondaryId };
		addDataKey(row);
		return row;
	});

/**
 * A construct's cassette associations, each with its own `dataKey`.
 *
 * @param {Object[]} [associations] cassette associations as the API returns them
 * @returns {Object[]} copies ready for the table; the argument is not modified
 */
export const prepareCassetteAssociations = (associations) =>
	(associations ?? []).map((association) => {
		const row = { ...association };
		addDataKey(row);
		return row;
	});

/**
 * A cassette association as its sub-resource takes it, without the `dataKey` the table keeps for itself.
 *
 * @param {Object} association
 * @returns {Object} a copy without `dataKey`
 */
export const stripCassetteAssociation = (association) => {
	/* eslint-disable-next-line no-unused-vars */
	const { dataKey, ...rest } = association;
	return rest;
};

/**
 * Copies of a construct's cassette associations for a new construct: each without its id, audit fields and
 * construct, its related notes copied the same way, so each is created afresh. The cassette, relation and evidence
 * each points to are kept.
 *
 * @param {Object[]} [associations] cassette associations as the API returns them or as the table holds them
 * @returns {Object[]} rows ready for the table
 */
export const buildCassetteAssociationCopies = (associations) =>
	prepareCassetteAssociations(
		(associations ?? []).map((association) => {
			/* eslint-disable-next-line no-unused-vars */
			const { dataKey, constructAssociationSubject, ...copy } = copyRow(association);
			copy.relatedNotes = (copy.relatedNotes ?? []).map(copyRow);
			return copy;
		})
	);

/**
 * Whether two lists hold the same cassette associations, by id, cassette and relation, and in any order.
 *
 * @param {Object[]} associations
 * @param {Object[]} otherAssociations
 * @returns {boolean}
 */
export const haveSameCassetteAssociations = (associations, otherAssociations) => {
	const keysOf = (rows) =>
		rows
			.map((row) =>
				JSON.stringify([row.id ?? null, row.constructCassetteAssociationObject?.id ?? null, row.relation?.name ?? null])
			)
			.sort();
	const otherKeys = keysOf(otherAssociations);
	return (
		associations.length === otherAssociations.length && keysOf(associations).every((key, ix) => key === otherKeys[ix])
	);
};

/**
 * The lists a construct holds through sub-resources of its own rather than in its payload, keyed by the name the
 * detail page provides each under, in the order the page saves them. Each entry configures `useEntitySubResource`,
 * and carries `buildCopies`, which turns the rows a construct holds, as the API returns them or as the table holds
 * them, into rows for a new construct, and `section`, the form field whose section shows the list.
 */
export const CONSTRUCT_SUB_RESOURCES = {
	constructSynonyms: {
		...slotAnnotationList({
			path: 'synonyms',
			label: 'synonyms',
			errorField: 'constructSynonyms',
			fieldsOf: synonymFields,
		}),
		section: 'Synonyms',
	},
	secondaryIdentifiers: {
		path: 'secondaryids',
		label: 'secondary IDs',
		errorField: 'secondaryIdentifiers',
		section: 'Secondary IDs',
		prepare: prepareSecondaryIdentifiers,
		strip: (row) => row.secondaryId,
		isSame: sameRowsBy((row) => row.secondaryId || ''),
		buildCopies: (rows) =>
			prepareSecondaryIdentifiers((rows ?? []).map((row) => (typeof row === 'string' ? row : row.secondaryId))),
	},
	constructCassetteAssociations: {
		path: 'cassetteassociations',
		label: 'cassettes',
		errorField: 'constructCassetteAssociations',
		section: 'Cassettes',
		prepare: prepareCassetteAssociations,
		strip: stripCassetteAssociation,
		isSame: haveSameCassetteAssociations,
		buildCopies: buildCassetteAssociationCopies,
	},
	relatedNotes: {
		path: 'relatednotes',
		label: 'related notes',
		errorField: 'relatedNotes',
		section: 'Related Notes',
		prepare: prepareRelatedNotes,
		strip: stripRelatedNote,
		isSame: haveSameRelatedNotes,
		buildCopies: buildRelatedNoteCopies,
	},
	references: {
		path: 'references',
		label: 'references',
		errorField: 'references',
		section: 'References',
		prepare: prepareReferences,
		strip: stripReference,
		isSame: haveSameReferences,
		buildCopies: prepareReferences,
	},
};
