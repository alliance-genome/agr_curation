import { findDuplicateStrAssociations } from '../associatedSTRs/strAssociationRows';

const CONTAINS = { id: 1, name: 'contains' };
const TARGETS = { id: 2, name: 'targets' };
const firstStr = { id: 31, primaryExternalId: 'ZFIN:STR-1' };
const secondStr = { id: 32, primaryExternalId: 'ZFIN:STR-2' };

const row = (dataKey, relation, str, id) => ({
	...(id ? { id } : {}),
	dataKey,
	relation,
	agmSequenceTargetingReagentAssociationObject: str,
});

describe('findDuplicateStrAssociations', () => {
	it('returns nothing when every relation and STR pair is different', () => {
		const rows = [row('a', CONTAINS, firstStr, 11), row('b', CONTAINS, secondStr, 12), row('c', TARGETS, firstStr)];
		expect(findDuplicateStrAssociations(rows)).toEqual([]);
	});

	it('returns the new row, not the stored one, when a new row above it repeats it', () => {
		const rows = [row('new', CONTAINS, firstStr), row('stored', CONTAINS, firstStr, 11)];
		expect(findDuplicateStrAssociations(rows)).toEqual(['new']);
	});

	it('returns the later of two stored rows, and of two new rows, that repeat each other', () => {
		expect(findDuplicateStrAssociations([row('a', CONTAINS, firstStr, 11), row('b', CONTAINS, firstStr, 12)])).toEqual([
			'b',
		]);
		expect(findDuplicateStrAssociations([row('a', CONTAINS, firstStr), row('b', CONTAINS, firstStr)])).toEqual(['b']);
	});

	it('compares relations by name', () => {
		const rows = [row('stored', CONTAINS, firstStr, 11), row('new', { name: 'contains' }, firstStr)];
		expect(findDuplicateStrAssociations(rows)).toEqual(['new']);
	});

	it('leaves out rows without a relation or a picked STR', () => {
		const typedStr = { primaryExternalId: 'ZFIN:STR-1' };
		const rows = [
			row('stored', CONTAINS, firstStr, 11),
			row('noRelation', null, firstStr),
			row('noRelationAgain', null, firstStr),
			row('typed', CONTAINS, typedStr),
			row('noStr', CONTAINS, null),
			row('typedAgain', CONTAINS, typedStr),
		];
		expect(findDuplicateStrAssociations(rows)).toEqual([]);
	});
});
