import {
	capitalize,
	encodeIdentifier,
	errorMessageOf,
	getDetailIdentifier,
	getRefString,
	labelWithIdentifier,
	removeInvalidFilters,
	removeInvalidSorts,
	sanitizeFormattingHtml,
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

describe('sanitizeFormattingHtml', () => {
	it('Keeps formatting tags', () => {
		expect(sanitizeFormattingHtml('Pax6<sup>Sey</sup>')).toEqual('Pax6<sup>Sey</sup>');
		expect(sanitizeFormattingHtml('<i>w</i><sub>1118</sub><b>x</b>')).toEqual('<i>w</i><sub>1118</sub><b>x</b>');
	});

	it('Keeps em and small tags', () => {
		expect(sanitizeFormattingHtml('1-<em>O</em>-acyl-2-β-<small>D</small>-glucosyl')).toEqual(
			'1-<em>O</em>-acyl-2-β-<small>D</small>-glucosyl'
		);
	});

	it('Keeps an http(s) link, with only its href, opening in a new tab', () => {
		const sanitizedLink =
			'<a href="https://en.wikipedia.org/wiki/SERCA" target="_blank" rel="noopener noreferrer">SERCA</a>';
		expect(sanitizeFormattingHtml('<a href="https://en.wikipedia.org/wiki/SERCA" target="_blank">SERCA</a>')).toEqual(
			sanitizedLink
		);
		expect(sanitizeFormattingHtml("<a href='http://zfin.org/a.html'>ear</a>")).toEqual(
			'<a href="http://zfin.org/a.html" target="_blank" rel="noopener noreferrer">ear</a>'
		);
		expect(sanitizeFormattingHtml(sanitizedLink)).toEqual(sanitizedLink);
	});

	it('Shows a link as text when its href is not http(s) or it has other attributes', () => {
		expect(sanitizeFormattingHtml('<a href="javascript:alert(1)">x</a>')).toEqual(
			'&lt;a href="javascript:alert(1)"&gt;x'
		);
		expect(sanitizeFormattingHtml('<a href="https://x.org" onclick="alert(1)">x</a>')).toEqual(
			'&lt;a href="https://x.org" onclick="alert(1)"&gt;x'
		);
		expect(sanitizeFormattingHtml('<a href="https://x.org/"onmouseover="alert(1)">x</a>')).toEqual(
			'&lt;a href="https://x.org/"onmouseover="alert(1)"&gt;x'
		);
		expect(sanitizeFormattingHtml('<a href=https://x.org>x</a>')).toEqual('&lt;a href=https://x.org&gt;x');
	});

	it('Closes a link left open', () => {
		expect(sanitizeFormattingHtml('<a href="https://x.org">x')).toEqual(
			'<a href="https://x.org" target="_blank" rel="noopener noreferrer">x</a>'
		);
	});

	it('Lower-cases formatting tags', () => {
		expect(sanitizeFormattingHtml('Pax6<SUP>Sey</SUP>')).toEqual('Pax6<sup>Sey</sup>');
	});

	it('Escapes a "<" or ">" that is not part of a formatting tag', () => {
		expect(sanitizeFormattingHtml('Gramd1b<tm1.1Pton')).toEqual('Gramd1b&lt;tm1.1Pton');
		expect(sanitizeFormattingHtml('P{Yp1-scs<lacZ}unspecified')).toEqual('P{Yp1-scs&lt;lacZ}unspecified');
		expect(sanitizeFormattingHtml("beta-D-glucosyl-(1<->1')-ceramide")).toEqual(
			"beta-D-glucosyl-(1&lt;-&gt;1')-ceramide"
		);
	});

	it('Escapes a stray "<" inside a formatting tag', () => {
		expect(sanitizeFormattingHtml('Gt(ROSA)26Sor<sup>tm1<CAG-EGFP,-Lef1</sup>Baam')).toEqual(
			'Gt(ROSA)26Sor<sup>tm1&lt;CAG-EGFP,-Lef1</sup>Baam'
		);
	});

	it('Shows other tags, and formatting tags with attributes, as text', () => {
		expect(sanitizeFormattingHtml('<img src=x onerror=alert(1)>')).toEqual('&lt;img src=x onerror=alert(1)&gt;');
		expect(sanitizeFormattingHtml('<sup onclick=alert(1)>a</sup>')).toEqual('&lt;sup onclick=alert(1)&gt;a');
		expect(sanitizeFormattingHtml('<script>alert(1)</script>')).toEqual('&lt;script&gt;alert(1)&lt;/script&gt;');
	});

	it('Keeps entities', () => {
		expect(sanitizeFormattingHtml('+10&Delta;')).toEqual('+10&Delta;');
		expect(sanitizeFormattingHtml('2B-&gt;2A')).toEqual('2B-&gt;2A');
		expect(sanitizeFormattingHtml('Texas A&M')).toEqual('Texas A&M');
	});

	it('Closes tags left open', () => {
		expect(sanitizeFormattingHtml('a<sup>b<i>c')).toEqual('a<sup>b<i>c</i></sup>');
	});

	it('Drops closing tags with no matching opening tag', () => {
		expect(sanitizeFormattingHtml('a</i>b')).toEqual('ab');
	});

	it('Closes the tags opened inside a tag when that tag closes', () => {
		expect(sanitizeFormattingHtml('<sup>a<i>b</sup>c</i>')).toEqual('<sup>a<i>b</i></sup>c');
	});

	it('Gives the same result when run on its own result', () => {
		const sanitized = sanitizeFormattingHtml('Gt(ROSA)26Sor<sup>tm1<CAG-EGFP</sup>Baam<sup>x');
		expect(sanitizeFormattingHtml(sanitized)).toEqual(sanitized);
	});

	it('Gives an empty string for no text', () => {
		expect(sanitizeFormattingHtml(undefined)).toEqual('');
		expect(sanitizeFormattingHtml(null)).toEqual('');
	});
});

describe('labelWithIdentifier', () => {
	it('Puts the identifier in parentheses after the label', () => {
		expect(labelWithIdentifier('Pax6<sup>Sey</sup>', 'MGI:1')).toEqual('Pax6<sup>Sey</sup> (MGI:1)');
	});

	it('Sanitizes the label and the identifier', () => {
		expect(labelWithIdentifier('Gramd1b<tm1.1Pton', 'MGI:7626289')).toEqual('Gramd1b&lt;tm1.1Pton (MGI:7626289)');
		expect(labelWithIdentifier('Pax6', 'X:<img>')).toEqual('Pax6 (X:&lt;img&gt;)');
	});

	it('Closes a tag the label leaves open before the identifier', () => {
		expect(labelWithIdentifier('Pax6<sup>Sey', 'MGI:1')).toEqual('Pax6<sup>Sey</sup> (MGI:1)');
	});

	it('Gives whichever of the label and identifier exists', () => {
		expect(labelWithIdentifier('Pax6', '')).toEqual('Pax6');
		expect(labelWithIdentifier(null, 'MGI:1')).toEqual('MGI:1');
		expect(labelWithIdentifier(undefined, undefined)).toEqual('');
	});
});
