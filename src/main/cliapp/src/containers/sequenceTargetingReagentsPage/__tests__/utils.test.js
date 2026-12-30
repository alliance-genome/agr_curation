import {
	targetedGeneText,
	moreTargetedGenesText,
	targetedGenesFindParams,
	buildStrDetailPayload,
	buildStrRowPayload,
	buildNewStr,
	buildStrCopy,
	getPendingStrFields,
	summarizeTargetedGenes,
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
	const strType = { curie: 'SO:0000034' };
	const savedStr = { id: 7, name: 'MO1-pax6a', strType, taxon, internal: false, obsolete: false };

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

	it('sends an STR type that is cleared or was never set as null', () => {
		const str = { ...savedStr, strType: { curie: '' } };

		expect(buildStrDetailPayload(str).strType).toBeNull();
		expect(str.strType).toEqual({ curie: '' });
		expect(buildStrDetailPayload({ ...savedStr, strType: undefined }).strType).toBeNull();
	});

	it('lists the fields that differ from the STR as saved, and none before it is read', () => {
		expect(getPendingStrFields({ ...savedStr, name: 'MO1-pax6ab', obsolete: true }, savedStr)).toEqual(
			new Set(['name', 'obsolete'])
		);
		expect(getPendingStrFields({ ...savedStr, taxon: { curie: '' } }, savedStr)).toEqual(new Set(['taxon']));
		expect(getPendingStrFields({ ...savedStr, strType: { curie: '' } }, savedStr)).toEqual(new Set(['strType']));
		expect(getPendingStrFields({ ...savedStr, strType: { curie: '' } }, { ...savedStr, strType: undefined })).toEqual(
			new Set()
		);
		expect(getPendingStrFields(savedStr, savedStr)).toEqual(new Set());
		expect(getPendingStrFields(savedStr, undefined)).toEqual(new Set());
	});
});

describe('STR create helpers', () => {
	const strType = { curie: 'SO:0000034' };
	const taxon = { curie: 'NCBITaxon:7955' };
	const storedStr = {
		id: 7,
		curie: 'AGRKB:112000000000007',
		name: 'MO1-pax6a',
		strType,
		taxon,
		dataProvider: { abbreviation: 'ZFIN' },
		internal: true,
		obsolete: true,
	};

	it('copies only the fields the create form edits, not obsolete', () => {
		expect(buildStrCopy(storedStr, () => true)).toEqual({
			type: 'SequenceTargetingReagent',
			name: 'MO1-pax6a',
			strType,
			taxon,
			internal: true,
			obsolete: false,
		});
	});

	it('leaves the values of hidden fields behind', () => {
		expect(buildStrCopy(storedStr, () => false)).toEqual({ ...buildNewStr(), name: 'MO1-pax6a', taxon });
	});
});

describe('STR row save helpers', () => {
	it('sends every list, as the API clears a missing one, and leaves the row as it is', () => {
		const str = {
			id: 7,
			name: 'MO1-pax6a',
			strType: { curie: 'SO:0000034' },
			taxon: { curie: 'NCBITaxon:7955' },
			synonyms: ['MO1, splice'],
			crossReferences: [{ id: 1, referencedCurie: 'ZFIN:1', dataKey: 'a', resourceDescriptor: { prefix: 'ZFIN' } }],
			relatedNotes: [{ id: 2, freeText: 'note', dataKey: 'b' }],
			references: [{ id: 3, curie: 'AGRKB:101', shortCitation: 'Author' }],
			targetedGenesPreview: [{ geneSymbol: 'pax6a' }],
			targetedGeneCount: 1,
		};
		const original = structuredClone(str);

		expect(buildStrRowPayload(str)).toEqual({
			id: 7,
			name: 'MO1-pax6a',
			strType: { curie: 'SO:0000034' },
			taxon: { curie: 'NCBITaxon:7955' },
			synonyms: ['MO1, splice'],
			secondaryIdentifiers: [],
			crossReferences: [{ id: 1, referencedCurie: 'ZFIN:1' }],
			relatedNotes: [{ id: 2, freeText: 'note' }],
			references: [{ type: 'Reference', curie: 'AGRKB:101' }],
		});
		expect(str).toEqual(original);
	});

	it('sends a cleared taxon as unset', () => {
		expect(buildStrRowPayload({ id: 7, taxon: null }).taxon).toBeUndefined();
	});

	it('summarizes the targeted genes as the search results do, stored ones first', () => {
		const association = (id, gene) => ({
			id,
			relation: { name: 'targets' },
			sequenceTargetingReagentGeneAssociationObject: gene,
		});
		const summary = summarizeTargetedGenes([
			association(undefined, { curie: 'AGRKB:1', geneSymbol: { displayText: 'new' } }),
			...[1, 2, 3, 4].map((id) => association(id, { modInternalId: `gene-${id}` })),
			association(5, { primaryExternalId: 'ZFIN:5', modInternalId: 'gene-5', curie: 'AGRKB:5' }),
		]);

		expect(summary.targetedGeneCount).toBe(6);
		expect(summary.targetedGenesPreview).toHaveLength(5);
		expect(summary.targetedGenesPreview[0]).toEqual({
			relation: 'targets',
			geneSymbol: null,
			geneIdentifier: 'gene-1',
		});
		expect(summary.targetedGenesPreview[4].geneIdentifier).toBe('ZFIN:5');
	});
});
