import { asTypedCassette, cassetteDisplayValue, cassetteLabel, constructCassettesFilter } from '../utils';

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
