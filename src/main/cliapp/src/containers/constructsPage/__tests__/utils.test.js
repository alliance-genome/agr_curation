import {
	asTypedCassette,
	buildConstructCopy,
	buildConstructCreatePayload,
	buildNewConstruct,
	cassetteDisplayValue,
	cassetteLabel,
	constructCassettesFilter,
} from '../utils';
import { buildCassetteAssociationCopies, CONSTRUCT_SUB_RESOURCES } from '../constants';

describe('cassetteLabel', () => {
	it('uses the symbol, and the identifier when there is none', () => {
		expect(
			cassetteLabel({
				primaryExternalId: 'ZFIN:ZDB-TGCONSTRCT-260422-7_cas',
				cassetteSymbol: { displayText: 'Tg(tnfa:EGFP)' },
			})
		).toEqual('Tg(tnfa:EGFP)');
		expect(cassetteLabel({ modInternalId: 'MGI:6201321_cas' })).toEqual('MGI:6201321_cas');
		expect(cassetteLabel(undefined)).toEqual('');
	});
});

describe('constructCassettesFilter', () => {
	it('restricts the search to the ids of the associated cassettes', () => {
		expect(
			constructCassettesFilter([
				{ constructCassetteAssociationObject: { id: 200096001 } },
				{ constructCassetteAssociationObject: { id: 200096107 } },
			])
		).toEqual({ constructCassettesFilter: { id: { queryString: '200096001 200096107', tokenOperator: 'OR' } } });
	});

	it('is null when there are no cassettes', () => {
		expect(constructCassettesFilter([])).toBeNull();
		expect(constructCassettesFilter(undefined)).toBeNull();
	});
});

describe('cassetteDisplayValue', () => {
	it('shows the symbol with the identifier, and the identifier alone when there is no symbol', () => {
		expect(
			cassetteDisplayValue({
				primaryExternalId: 'ZFIN:ZDB-TGCONSTRCT-260422-7_cas',
				cassetteSymbol: { displayText: 'Tg(tnfa:EGFP)' },
			})
		).toEqual('Tg(tnfa:EGFP) (ZFIN:ZDB-TGCONSTRCT-260422-7_cas)');
		expect(cassetteDisplayValue({ modInternalId: 'MGI:6201321_cas' })).toEqual('MGI:6201321_cas');
		expect(cassetteDisplayValue(undefined)).toEqual('');
	});
});

describe('asTypedCassette', () => {
	it('marks typed text as a cassette, so the save can report it on its row', () => {
		expect(asTypedCassette({ primaryExternalId: 'not-a-cassette' })).toEqual({
			primaryExternalId: 'not-a-cassette',
			type: 'Cassette',
		});
	});

	it('leaves a picked cassette and an emptied value alone', () => {
		const picked = { id: 200097097, type: 'Cassette', primaryExternalId: 'ZFIN:ZDB-TGCONSTRCT-230517-1_cas' };
		expect(asTypedCassette(picked)).toBe(picked);
		expect(asTypedCassette(null)).toBeNull();
	});
});

describe('buildNewConstruct', () => {
	it('starts with an empty symbol and the flags unset', () => {
		expect(buildNewConstruct()).toEqual({
			type: 'Construct',
			constructSymbol: expect.objectContaining({ displayText: '', formatText: '' }),
			placeholder: false,
			internal: false,
			obsolete: false,
		});
	});
});

describe('buildConstructCreatePayload', () => {
	it('carries the type the API reads to build a construct', () => {
		expect(buildConstructCreatePayload({ internal: true })).toEqual({ internal: true, type: 'Construct' });
	});
});

const STORED_CONSTRUCT = {
	id: 7,
	curie: 'AGRKB:102000000000007',
	primaryExternalId: 'ZFIN:ZDB-TGCONSTRCT-070117-175',
	uniqueId: 'Tg(abc)',
	dataProvider: { abbreviation: 'ZFIN' },
	placeholder: true,
	internal: true,
	obsolete: true,
	constructSymbol: { id: 51, displayText: 'Tg(abc)', formatText: 'Tg(abc)', createdBy: { id: 1 } },
	constructFullName: { id: 52, displayText: 'abc', formatText: 'abc' },
};

describe('buildConstructCopy', () => {
	it('leaves behind the values of hidden fields', () => {
		const copy = buildConstructCopy(STORED_CONSTRUCT, (field) => !['Name', 'Internal', 'Placeholder'].includes(field));

		expect(copy.constructFullName).toBeNull();
		expect(copy.internal).toBe(false);
		expect(copy.placeholder).toBe(false);
		expect(copy.constructSymbol).toEqual({ displayText: 'Tg(abc)', formatText: 'Tg(abc)' });
	});

	it("keeps the fields the create form edits, without the stored construct's ids", () => {
		const copy = buildConstructCopy(STORED_CONSTRUCT, () => true);
		expect(copy).toEqual({
			type: 'Construct',
			placeholder: true,
			internal: true,
			obsolete: false,
			constructSymbol: { displayText: 'Tg(abc)', formatText: 'Tg(abc)' },
			constructFullName: { displayText: 'abc', formatText: 'abc' },
		});
	});
});

describe('buildCassetteAssociationCopies', () => {
	it('keeps the cassette and relation, and drops the ids and the construct', () => {
		const [copy] = buildCassetteAssociationCopies([
			{
				id: 3,
				dataKey: 'old',
				constructAssociationSubject: { id: 7 },
				constructCassetteAssociationObject: { id: 200 },
				relation: { name: 'is_regulated_by' },
				relatedNotes: [{ id: 9, freeText: 'note' }],
			},
		]);

		expect(copy.id).toBeUndefined();
		expect(copy.constructAssociationSubject).toBeUndefined();
		expect(copy.dataKey).toBeDefined();
		expect(copy.dataKey).not.toEqual('old');
		expect(copy.constructCassetteAssociationObject).toEqual({ id: 200 });
		expect(copy.relation).toEqual({ name: 'is_regulated_by' });
		expect(copy.relatedNotes).toEqual([{ freeText: 'note' }]);
	});
});

describe('secondary ID copies', () => {
	it('reads the IDs as the API returns them and as the table holds them', () => {
		const { buildCopies } = CONSTRUCT_SUB_RESOURCES.secondaryIdentifiers;

		expect(buildCopies(['A', { secondaryId: 'B', dataKey: 'x' }]).map((row) => row.secondaryId)).toEqual(['A', 'B']);
	});
});
