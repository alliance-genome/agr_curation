import { getPendingAgmFields } from '../utils';

const saved = {
	agmFullName: { displayText: 'AB', formatText: 'AB', nameType: { name: 'full_name' } },
	subtype: { name: 'fish' },
	taxon: { curie: 'NCBITaxon:7955' },
	internal: false,
	obsolete: false,
};

describe('getPendingAgmFields', () => {
	it('has nothing pending for the AGM as saved, or before one is saved', () => {
		expect(getPendingAgmFields(structuredClone(saved), saved)).toEqual(new Set());
		expect(getPendingAgmFields(saved, null)).toEqual(new Set());
	});

	it('marks a changed name, subtype, internal and obsolete', () => {
		const edited = {
			...saved,
			agmFullName: { ...saved.agmFullName, displayText: 'AB2' },
			subtype: null,
			internal: true,
			obsolete: true,
		};

		expect(getPendingAgmFields(edited, saved)).toEqual(new Set(['agmFullName', 'subtype', 'internal', 'obsolete']));
	});

	it('marks a cleared or retyped taxon, but not a typed curie equal to the saved one', () => {
		expect(getPendingAgmFields({ ...saved, taxon: undefined }, saved)).toEqual(new Set(['taxon']));
		expect(getPendingAgmFields({ ...saved, taxon: { curie: 'NCBITaxon:6239' } }, saved)).toEqual(new Set(['taxon']));
		expect(getPendingAgmFields({ ...saved, taxon: { curie: 'NCBITaxon:7955' } }, saved)).toEqual(new Set());
	});

	it('reads an unset taxon and an empty one as the same', () => {
		expect(getPendingAgmFields({ ...saved, taxon: { curie: '' } }, { ...saved, taxon: undefined })).toEqual(new Set());
	});
});
