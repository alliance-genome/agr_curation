import {
	capitalize,
	encodeIdentifier,
	errorMessageOf,
	getDetailIdentifier,
	getRefString,
	removeInvalidFilters,
	removeInvalidSorts,
} from '../utils';

describe('removeInvalidFilters', () => {
	it('All Valid fields', () => {
		const localStorageFilters = {
			objectFilter: {
				'diseaseAnnotationObject.name': {
					queryString: 'j',
					tokenOperator: 'AND',
				},
				'diseaseAnnotationObject.curie': {
					queryString: 'j',
					tokenOperator: 'AND',
				},
			},
			negatedFilter: {
				negated: {
					queryString: 'true',
					tokenOperator: 'OR',
				},
			},
			primaryExternalIdFilter: {
				primaryExternalId: {
					queryString: 's',
					tokenOperator: 'AND',
				},
			},
		};
		const newFilters = removeInvalidFilters(localStorageFilters);
		expect(newFilters).toEqual(localStorageFilters);
	});

	it('One invalid field', () => {
		const localStorageFilters = {
			objectFilter: {
				'diseaseAnnotationObject.invalidName': {
					queryString: 'j',
					tokenOperator: 'AND',
				},
				'diseaseAnnotationObject.curie': {
					queryString: 'j',
					tokenOperator: 'AND',
				},
			},
			negatedFilter: {
				negated: {
					queryString: 'true',
					tokenOperator: 'OR',
				},
			},
			primaryExternalIdFilter: {
				primaryExternalId: {
					queryString: 's',
					tokenOperator: 'AND',
				},
			},
		};

		const newFilters = removeInvalidFilters(localStorageFilters);

		expect(newFilters).toEqual({
			objectFilter: {
				'diseaseAnnotationObject.curie': {
					queryString: 'j',
					tokenOperator: 'AND',
				},
			},
			negatedFilter: {
				negated: {
					queryString: 'true',
					tokenOperator: 'OR',
				},
			},
			primaryExternalIdFilter: {
				primaryExternalId: {
					queryString: 's',
					tokenOperator: 'AND',
				},
			},
		});
	});

	it('All invalid fields', () => {
		const localStorageFilters = {
			objectFilter: {
				'diseaseAnnotationObject.invalidName': {
					queryString: 'j',
					' tokenOperator': 'AND',
				},
				'diseaseAnnotationObject.invalidCurie': {
					queryString: 'j',
					tokenOperator: 'AND',
				},
			},
			negatedFilter: {
				invalidNegated: {
					queryString: 'true',
					tokenOperator: 'OR',
				},
			},
			primaryExternalIdFilter: {
				invalidPrimaryExternalId: {
					queryString: 's',
					tokenOperator: 'AND',
				},
			},
		};

		const newFilters = removeInvalidFilters(localStorageFilters);
		expect(newFilters).toEqual({});
	});
});

describe('removeInvalidSorts', () => {
	it('All Valid fields', () => {
		const localMultiSortMeta = [
			{
				field: 'negated',
				order: 1,
			},
			{
				field: 'diseaseAnnotationObject.name',
				order: 1,
			},
			{
				field: 'diseaseAnnotationSubject.symbol',
				order: 1,
			},
		];
		const newSorts = removeInvalidSorts(localMultiSortMeta);
		expect(newSorts).toEqual(localMultiSortMeta);
	});

	it('One invalid field', () => {
		const localMultiSortMeta = [
			{
				field: 'invalidNegated',
				order: 1,
			},
			{
				field: 'diseaseAnnotationObject.name',
				order: 1,
			},
			{
				field: 'diseaseAnnotationSubject.symbol',
				order: 1,
			},
		];

		const newSorts = removeInvalidSorts(localMultiSortMeta);
		expect(newSorts).toEqual([
			{
				field: 'diseaseAnnotationObject.name',
				order: 1,
			},
			{
				field: 'diseaseAnnotationSubject.symbol',
				order: 1,
			},
		]);
	});

	it('All invalid fields', () => {
		const localMultiSortMeta = [
			{
				field: 'invalidNegated',
				order: 1,
			},
			{
				field: 'diseaseAnnotationObject.invalidName',
				order: 1,
			},
			{
				field: 'diseaseAnnotationSubject.invalidSymbol',
				order: 1,
			},
		];

		const newSorts = removeInvalidSorts(localMultiSortMeta);
		expect(newSorts).toEqual([]);
	});
});

describe('getRefString', () => {
	it('orders curies by prefix then alphabetically ', () => {
		const referenceItem = {
			curie: 'CURIE',
			cross_references: [
				{ curie: 'PMID:123' },
				{ curie: 'FB:456' },
				{ curie: 'MGI:789' },
				{ curie: 'RGD:012' },
				{ curie: 'SGD:345' },
				{ curie: 'WB:678' },
				{ curie: 'ZFIN:901' },
				{ curie: 'XYZ:234' },
				{ curie: 'ABC:567' },
			],
		};

		const result = getRefString(referenceItem);

		expect(result).toBe('PMID:123 (FB:456|MGI:789|RGD:012|SGD:345|WB:678|ZFIN:901|ABC:567|XYZ:234|CURIE)');
	});

	it('should return without any errors when referenceItem is null', () => {
		const referenceItem = null;
		expect(getRefString(referenceItem)).toBeUndefined();
	});

	it('should return referenceItem.curie when referenceItem has no cross_references or crossReferences', () => {
		const referenceItem = {
			curie: 'CURIE',
		};
		expect(getRefString(referenceItem)).toBe(referenceItem.curie);
	});

	it('should return referenceItem.curie when referenceItem has cross_references and crossReferences with empty arrays', () => {
		const referenceItem = {
			curie: 'CURIE',
			cross_references: [],
			crossReferences: [],
		};
		expect(getRefString(referenceItem)).toBe(referenceItem.curie);
	});
});

describe('errorMessageOf', () => {
	it("Gives the API's error message", () => {
		expect(errorMessageOf({ response: { status: 400, data: { errorMessage: 'Could not update Allele' } } })).toEqual(
			'Could not update Allele'
		);
	});

	it('Gives the status when the API sends no message', () => {
		expect(errorMessageOf({ response: { status: 500, statusText: 'Server Error', data: {} } })).toEqual(
			'500 Server Error'
		);
		expect(errorMessageOf({ response: { status: 502, statusText: '' } })).toEqual('502');
	});

	it("Gives the error's own message when the request got no response", () => {
		expect(errorMessageOf(new Error('Network Error'))).toEqual('Network Error');
	});
});

describe('capitalize', () => {
	it('Puts the first letter in upper case and leaves the rest', () => {
		expect(capitalize('gene associations')).toEqual('Gene associations');
	});
});

describe('encodeIdentifier', () => {
	it('Encodes the characters that would end or change a URL path', () => {
		expect(encodeIdentifier('WB:WBsf#Cjap.Contig6#376#+#SL2')).toEqual('WB:WBsf%23Cjap.Contig6%23376%23%2B%23SL2');
		expect(encodeIdentifier('MGI:1?a=b/c')).toEqual('MGI:1%3Fa%3Db%2Fc');
	});

	it('Leaves the colons of a curie readable', () => {
		expect(encodeIdentifier('AGRKB:105000001495029')).toEqual('AGRKB:105000001495029');
	});
});

describe('getDetailIdentifier', () => {
	it('Prefers the curie over the primary external ID', () => {
		expect(getDetailIdentifier({ curie: 'AGRKB:105000001495029', primaryExternalId: 'WB:WBsf#SL2' })).toEqual(
			'AGRKB:105000001495029'
		);
	});

	it('Falls back to the primary external ID, then the MOD internal ID, without a curie', () => {
		expect(getDetailIdentifier({ curie: null, primaryExternalId: 'WB:WBsf#SL2', modInternalId: 'm1' })).toEqual(
			'WB:WBsf#SL2'
		);
		expect(getDetailIdentifier({ modInternalId: 'm1' })).toEqual('m1');
	});

	it('Gives null for no entity', () => {
		expect(getDetailIdentifier(undefined)).toBeNull();
	});
});
