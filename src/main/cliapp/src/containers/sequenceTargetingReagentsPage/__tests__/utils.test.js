import {
	targetedGeneText,
	moreTargetedGenesText,
	targetedGenesFindParams,
	buildStrDetailPayload,
	getPendingStrFields,
} from '../utils';

describe('targeted gene helpers', () => {
	it('shows relation and symbol, or the identifier without a symbol', () => {
		expect(targetedGeneText({ relation: 'targets', geneSymbol: 'pcdh1a', geneIdentifier: 'ZFIN:1' })).toEqual(
			'targets: pcdh1a'
		);
		expect(targetedGeneText({ relation: 'targets', geneIdentifier: 'ZFIN:1' })).toEqual('targets: ZFIN:1');
		expect(targetedGeneText({ geneSymbol: 'pcdh1a' })).toEqual('pcdh1a');
	});

	it('counts the genes beyond the preview', () => {
		expect(moreTargetedGenesText(627, 5)).toEqual('and 622 more');
		expect(moreTargetedGenesText(3, 3)).toBeNull();
		expect(moreTargetedGenesText(undefined, 0)).toBeNull();
	});

	it('restricts the association find to one STR', () => {
		expect(targetedGenesFindParams(2001)).toEqual({ 'sequenceTargetingReagentAssociationSubject.id': 2001 });
	});
});

describe('STR detail save helpers', () => {
	const taxon = { curie: 'NCBITaxon:7955' };
	const savedStr = { id: 7, name: 'MO1-pax6a', taxon, internal: false, obsolete: false };

	it("sends the STR with its taxon, leaving the form's copy as it is", () => {
		const str = { ...savedStr, name: 'MO1-pax6ab' };

		expect(buildStrDetailPayload(str)).toEqual({ ...savedStr, name: 'MO1-pax6ab' });
		expect(str.taxon).toBe(taxon);
	});

	it('leaves the association lists out', () => {
		const str = {
			...savedStr,
			sequenceTargetingReagentGeneAssociations: [{ id: 1 }],
			agmSequenceTargetingReagentAssociations: [{ id: 2 }],
		};

		expect(buildStrDetailPayload(str)).toEqual(savedStr);
		expect(str.sequenceTargetingReagentGeneAssociations).toEqual([{ id: 1 }]);
	});

	it('sends a taxon cleared to a blank curie as unset', () => {
		const str = { ...savedStr, taxon: { curie: '' } };

		expect(buildStrDetailPayload(str).taxon).toBeUndefined();
		expect(str.taxon).toEqual({ curie: '' });
	});

	it('lists the fields that differ from the STR as saved, and none before it is read', () => {
		expect(getPendingStrFields({ ...savedStr, name: 'MO1-pax6ab', obsolete: true }, savedStr)).toEqual(
			new Set(['name', 'obsolete'])
		);
		expect(getPendingStrFields({ ...savedStr, taxon: { curie: '' } }, savedStr)).toEqual(new Set(['taxon']));
		expect(getPendingStrFields(savedStr, savedStr)).toEqual(new Set());
		expect(getPendingStrFields(savedStr, undefined)).toEqual(new Set());
	});
});
