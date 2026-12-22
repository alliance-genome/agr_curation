import { useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Dialog } from 'primereact/dialog';
import { EllipsisTableCell } from '../../../components/EllipsisTableCell';
import { StringListTemplate } from '../../../components/Templates/StringListTemplate';
import { TextDialogTemplate } from '../../../components/Templates/dialog/TextDialogTemplate';
import { getRefStrings } from '../../../utils/utils';

export const getSequenceOfReferenceAccessionNumber = (hgvs) => {
	if (!hgvs || !hgvs.includes(':')) return null;
	return `RefSeq:${hgvs.split(':')[0]}`;
};

const soTermText = (term) => {
	if (!term) return null;
	if (term.name && term.curie) return `${term.name} (${term.curie})`;
	return term.name || term.curie;
};

const textTemplate = (value) => <EllipsisTableCell>{value}</EllipsisTableCell>;

const SEQUENCE_DIALOG_THRESHOLD = 1000;
const SEQUENCE_PREVIEW_LENGTH = 100;

/**
 * Read-only table of a variant's genomic locations. Sequences wrap within their cell, and those
 * longer than 1000 bases show a short preview with a link that opens the full sequence in a dialog.
 *
 * @param {Object} props
 * @param {Object[]} props.genomicLocations - the variant's genomic location associations
 * @param {string} [props.emptyMessage] - shown when there are no genomic locations
 */
export const GenomicLocationsTable = ({ genomicLocations, emptyMessage }) => {
	const [sequenceDialog, setSequenceDialog] = useState(null);
	const [isSequenceDialogVisible, setIsSequenceDialogVisible] = useState(false);

	const handleSequenceDialogOpen = (sequenceDialogData) => {
		setSequenceDialog(sequenceDialogData);
		setIsSequenceDialogVisible(true);
	};

	const sequenceTemplate = (header, value) => {
		if (!value || value.length <= SEQUENCE_DIALOG_THRESHOLD) {
			return <div className="wrap-word w-max max-w-25rem">{value}</div>;
		}
		return (
			<div className="wrap-word w-max max-w-25rem">
				{`${value.slice(0, SEQUENCE_PREVIEW_LENGTH)}…`}
				<div className="mt-3">
					<TextDialogTemplate
						entity={{ header, sequence: value }}
						handleOpen={handleSequenceDialogOpen}
						text={`View full sequence (${value.length.toLocaleString()} bp)`}
					/>
				</div>
			</div>
		);
	};

	return (
		<>
			<DataTable value={genomicLocations} dataKey="id" showGridlines scrollable emptyMessage={emptyMessage}>
				<Column field="relation.name" header="Relation" body={(rowData) => textTemplate(rowData.relation?.name)} />
				<Column
					field="variantGenomicLocationAssociationObject.name"
					header="Chromosome"
					body={(rowData) => textTemplate(rowData.variantGenomicLocationAssociationObject?.name)}
				/>
				<Column
					field="variantGenomicLocationAssociationObject.genomeAssembly.primaryExternalId"
					header="Assembly"
					body={(rowData) =>
						textTemplate(rowData.variantGenomicLocationAssociationObject?.genomeAssembly?.primaryExternalId)
					}
				/>
				<Column
					field="variationStrand"
					header="Variation Strand"
					body={(rowData) => textTemplate(rowData.variationStrand)}
				/>
				<Column field="start" header="Start" body={(rowData) => textTemplate(rowData.start)} />
				<Column field="end" header="End" body={(rowData) => textTemplate(rowData.end)} />
				<Column field="hgvs" header="HGVS Name" body={(rowData) => textTemplate(rowData.hgvs)} />
				<Column
					header="Sequence of Reference Accession Number"
					body={(rowData) => textTemplate(getSequenceOfReferenceAccessionNumber(rowData.hgvs))}
				/>
				<Column
					field="referenceSequence"
					header="Reference Sequence"
					body={(rowData) => sequenceTemplate('Reference Sequence', rowData.referenceSequence)}
				/>
				<Column
					field="variantSequence"
					header="Variant Sequence"
					body={(rowData) => sequenceTemplate('Variant Sequence', rowData.variantSequence)}
				/>
				<Column
					field="consequence.name"
					header="Consequence"
					body={(rowData) => textTemplate(soTermText(rowData.consequence))}
				/>
				<Column
					field="curatedConsequence.name"
					header="Curated Consequence"
					body={(rowData) => textTemplate(soTermText(rowData.curatedConsequence))}
				/>
				<Column
					field="numberAdditionalDnaBasePairs"
					header="Number of additional DNA base pairs"
					body={(rowData) => textTemplate(rowData.numberAdditionalDnaBasePairs)}
				/>
				<Column
					field="numberRemovedDnaBasePairs"
					header="Number of removed DNA base pairs"
					body={(rowData) => textTemplate(rowData.numberRemovedDnaBasePairs)}
				/>
				<Column
					field="insertedSequence"
					header="Inserted Sequence"
					body={(rowData) => sequenceTemplate('Inserted Sequence', rowData.insertedSequence)}
				/>
				<Column
					field="deletedSequence"
					header="Deleted Sequence"
					body={(rowData) => sequenceTemplate('Deleted Sequence', rowData.deletedSequence)}
				/>
				<Column field="paddedBase" header="Padded Base" body={(rowData) => textTemplate(rowData.paddedBase)} />
				<Column
					field="dnaMutationType.name"
					header="DNA Mutation Type"
					body={(rowData) => textTemplate(soTermText(rowData.dnaMutationType))}
				/>
				<Column
					field="geneLocalizationType.name"
					header="Gene Localization Type"
					body={(rowData) => textTemplate(soTermText(rowData.geneLocalizationType))}
				/>
				<Column
					field="evidence.curie"
					header="Evidence"
					body={(rowData) => <StringListTemplate list={getRefStrings(rowData.evidence)} />}
				/>
			</DataTable>
			<Dialog
				visible={isSequenceDialogVisible}
				className="w-8"
				modal
				onHide={() => setIsSequenceDialogVisible(false)}
				header={sequenceDialog && `${sequenceDialog.header} (${sequenceDialog.sequence.length.toLocaleString()} bp)`}
			>
				<div className="wrap-word">{sequenceDialog?.sequence}</div>
			</Dialog>
		</>
	);
};
