import React from 'react';
import { Tooltip } from 'primereact/tooltip';
import { getIdentifier, labelWithIdentifier } from '../../../utils/utils';
import { FormattingHtml } from '../../FormattingHtml';

export const EditorTooltip = ({ op, autocompleteHoverItem }) => {
	const identifier = getIdentifier(autocompleteHoverItem);
	const identifierText = `Indentifier: ${identifier}`;

	return (
		<>
			<Tooltip ref={op} style={{ width: '450px', maxWidth: '450px' }} position={'right'} mouseTrack mouseTrackLeft={30}>
				{identifier && (
					<div>
						{identifierText}
						<br />
					</div>
				)}
				{autocompleteHoverItem.name && (
					<div key={`name${autocompleteHoverItem.name.replace(/[^a-z0-9]/gi, '')}`}>
						Name: <FormattingHtml as="span" html={autocompleteHoverItem.name} />
					</div>
				)}
				{autocompleteHoverItem.agmFullName?.displayText && (
					<div key={`agmfullname${autocompleteHoverItem.agmFullName.displayText.replace(/[^a-z0-9]/gi, '')}`}>
						Name: <FormattingHtml as="span" html={autocompleteHoverItem.agmFullName.displayText} />
					</div>
				)}
				{autocompleteHoverItem.geneFullName?.displayText && (
					<div key={`genefullname${autocompleteHoverItem.geneFullName.displayText.replace(/[^a-z0-9]/gi, '')}`}>
						Name: <FormattingHtml as="span" html={autocompleteHoverItem.geneFullName.displayText} />
					</div>
				)}
				{autocompleteHoverItem.geneSystematicName?.displayText && (
					<div
						key={`genesystematicname${autocompleteHoverItem.geneSystematicName.displayText.replace(/[^a-z0-9]/gi, '')}`}
					>
						Systematic name: <FormattingHtml as="span" html={autocompleteHoverItem.geneSystematicName.displayText} />
					</div>
				)}
				{autocompleteHoverItem.alleleFullName?.displayText && (
					<div key={`allelefullname${autocompleteHoverItem.alleleFullName.displayText.replace(/[^a-z0-9]/gi, '')}`}>
						Name: <FormattingHtml as="span" html={autocompleteHoverItem.alleleFullName.displayText} />
					</div>
				)}
				{autocompleteHoverItem.handle && (
					<div key={`reference${autocompleteHoverItem.handle.replace(/[^a-z0-9]/gi, '')}`}>
						Handle:{' '}
						<FormattingHtml
							as="span"
							html={labelWithIdentifier(autocompleteHoverItem.handle, autocompleteHoverItem.singleReference)}
						/>
					</div>
				)}
				{autocompleteHoverItem.conditionSummary && (
					<div key={`condition${autocompleteHoverItem.conditionSummary.replace(/[^a-z0-9]/gi, '')}`}>
						Condition:{' '}
						<FormattingHtml
							as="span"
							html={labelWithIdentifier(autocompleteHoverItem.conditionSummary, autocompleteHoverItem.uniqueId)}
						/>
					</div>
				)}
				{autocompleteHoverItem.symbol && (
					<div key={`symbol${autocompleteHoverItem.symbol.replace(/[^a-z0-9]/gi, '')}`}>
						Symbol: <FormattingHtml as="span" html={autocompleteHoverItem.symbol} />
					</div>
				)}
				{autocompleteHoverItem.synonyms &&
					autocompleteHoverItem.synonyms.map((syn) => (
						<div key={`synonyms${syn.name ? syn.name.replace(/[^a-z0-9]/gi, '') : syn.replace(/[^a-z0-9]/gi, '')}`}>
							Synonym: {syn.name ? syn.name : syn}
						</div>
					))}
				{autocompleteHoverItem.agmSynonyms &&
					autocompleteHoverItem.agmSynonyms.map((syn) => (
						<div key={`agmsynonyms${syn.displayText.replace(/[^a-z0-9]/gi, '')}`}>
							Synonym: <FormattingHtml as="span" html={syn.displayText} />
						</div>
					))}
				{autocompleteHoverItem.geneSynonyms &&
					autocompleteHoverItem.geneSynonyms.map((syn) => (
						<div key={`genesynonyms${syn.displayText.replace(/[^a-z0-9]/gi, '')}`}>
							Synonym: <FormattingHtml as="span" html={syn.displayText} />
						</div>
					))}
				{autocompleteHoverItem.alleleSynonyms &&
					autocompleteHoverItem.alleleSynonyms.map((syn) => (
						<div key={`allelesynonyms${syn.displayText.replace(/[^a-z0-9]/gi, '')}`}>
							Synonym: <FormattingHtml as="span" html={syn.displayText} />
						</div>
					))}
				{autocompleteHoverItem.agmSecondaryIds &&
					autocompleteHoverItem.agmSecondaryIds.map((sid) => (
						<div key={`agmsecondaryIds${sid.secondaryId.replace(/[^a-z0-9]/gi, '')}`}>
							Secondary ID: <FormattingHtml as="span" html={sid.secondaryId} />
						</div>
					))}
				{autocompleteHoverItem.alleleSecondaryIds &&
					autocompleteHoverItem.alleleSecondaryIds.map((sid) => (
						<div key={`genesecondaryIds${sid.secondaryId.replace(/[^a-z0-9]/gi, '')}`}>
							Secondary ID: <FormattingHtml as="span" html={sid.secondaryId} />
						</div>
					))}
				{autocompleteHoverItem.geneSecondaryIds &&
					autocompleteHoverItem.geneSecondaryIds.map((sid) => (
						<div key={`allelesecondaryIds${sid.secondaryId.replace(/[^a-z0-9]/gi, '')}`}>
							Secondary ID: <FormattingHtml as="span" html={sid.secondaryId} />
						</div>
					))}
				{autocompleteHoverItem.crossReferences &&
					autocompleteHoverItem.crossReferences.map((crossReference) => (
						<div key={`crossReferences${crossReference.displayName.replace(/[^a-z0-9]/gi, '')}`}>
							Cross Reference: {crossReference.displayName}
						</div>
					))}
				{autocompleteHoverItem.cross_references &&
					autocompleteHoverItem.cross_references.map((crossReference) => (
						<div key={`crossReferences${crossReference.curie.replace(/[^a-z0-9]/gi, '')}`}>
							Cross Reference: {crossReference.curie}
						</div>
					))}
				{autocompleteHoverItem.secondaryIdentifiers &&
					autocompleteHoverItem.secondaryIdentifiers.map((si) => (
						<div
							key={`secondaryIdentifiers${si.name ? si.name.replace(/[^a-z0-9]/gi, '') : si.replace(/[^a-z0-9]/gi, '')}`}
						>
							Secondary Identifiers: {si.name ? si.name : si}
						</div>
					))}
			</Tooltip>
		</>
	);
};
