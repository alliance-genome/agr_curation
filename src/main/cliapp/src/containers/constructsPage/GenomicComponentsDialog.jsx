import React, { useRef, useState } from 'react';
import { Dialog } from 'primereact/dialog';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Tooltip } from 'primereact/tooltip';
import { ColumnGroup } from 'primereact/columngroup';
import { Row } from 'primereact/row';
import { EllipsisTableCell } from '../../components/EllipsisTableCell';
import { StringListTemplate } from '../../components/Templates/StringListTemplate';
import { Button } from 'primereact/button';
import { RelatedNotesReadOnlyDialog } from '../../components/RelatedNotesReadOnlyDialog';
import { getIdentifier, getRefStrings, labelWithIdentifier } from '../../utils/utils';
import { FormattingHtml } from '../../components/FormattingHtml';
import { ObjectListTemplate } from '../../components/Templates/ObjectListTemplate';
import { ontologyTermLabel } from '../../components/Editors/autocomplete/ontology/utils';

// "symbol (identifier)" of a gene or allele, "name (identifier)" of another genomic entity.
const genomicEntityDisplayValue = (genomicEntity) => {
	if (genomicEntity.geneSymbol || genomicEntity.alleleSymbol) {
		const symbolValue = genomicEntity.geneSymbol
			? genomicEntity.geneSymbol.displayText
			: genomicEntity.alleleSymbol.displayText;
		return labelWithIdentifier(symbolValue, getIdentifier(genomicEntity));
	}
	if (genomicEntity.name) {
		return labelWithIdentifier(genomicEntity.name, getIdentifier(genomicEntity));
	}
	return getIdentifier(genomicEntity);
};

/**
 * Read-only pop-up listing component associations: the genomic entity associations of a construct
 * or a cassette, or the transgenic tool associations of a cassette.
 *
 * @param {string} [props.objectField] - the association's component field
 * @param {string} [props.title] - the pop-up's heading
 * @param {Function} [props.getComponentLabel] - the label shown for a component, as formatting HTML
 * @param {boolean} [props.showNotesAndEvidence] - whether to show the Related Notes and Evidence columns; a
 *        transgenic tool association has neither (SCRUM-6654)
 * @param {boolean} [props.showComponentTypes] - whether to show the Component Types column, the SO terms of a
 *        cassette's genomic entity association; no other association has them (SCRUM-6895)
 */
export const GenomicComponentsDialog = ({
	originalComponentsData,
	setOriginalComponentsData,
	errorMessagesMainRow,
	setErrorMessagesMainRow,
	objectField = 'constructGenomicEntityAssociationObject',
	title = 'Component Associations',
	getComponentLabel = genomicEntityDisplayValue,
	showNotesAndEvidence = true,
	showComponentTypes = false,
}) => {
	const { originalComponents, dialog } = originalComponentsData;
	const [localComponents, setLocalComponents] = useState(null);
	const tableRef = useRef(null);

	const [relatedNotesData, setRelatedNotesData] = useState({
		relatedNotes: [],
		isInEdit: false,
		dialog: false,
		rowIndex: null,
		mainRowProps: {},
	});

	const showDialogHandler = () => {
		let _localComponents = cloneComponents(originalComponents);
		setLocalComponents(_localComponents);
	};

	const hideDialog = () => {
		setOriginalComponentsData((originalComponentsData) => {
			return {
				...originalComponentsData,
				dialog: false,
			};
		});
		let _localComponents = [];
		setLocalComponents(_localComponents);
	};

	const cloneComponents = (clonableComponents) => {
		let _clonableComponents = structuredClone(clonableComponents);
		if (_clonableComponents) {
			let counter = 0;
			_clonableComponents.forEach((note) => {
				note.dataKey = counter++;
			});
		} else {
			_clonableComponents = [];
		}
		return _clonableComponents;
	};

	const internalTemplate = (rowData) => {
		return <EllipsisTableCell>{JSON.stringify(rowData.internal)}</EllipsisTableCell>;
	};

	const obsoleteTemplate = (rowData) => {
		return <EllipsisTableCell>{JSON.stringify(rowData.obsolete)}</EllipsisTableCell>;
	};

	const handleRelatedNotesOpen = (event, rowData, isInEdit) => {
		let _relatedNotesData = {};
		_relatedNotesData['originalRelatedNotes'] = rowData.relatedNotes;
		_relatedNotesData['dialog'] = true;
		_relatedNotesData['isInEdit'] = isInEdit;
		setRelatedNotesData(() => ({
			..._relatedNotesData,
		}));
	};

	const relatedNotesTemplate = (rowData) => {
		if (rowData?.relatedNotes) {
			return (
				<Button
					className="p-button-text"
					onClick={(event) => {
						handleRelatedNotesOpen(event, rowData, false);
					}}
				>
					<span style={{ textDecoration: 'underline' }}>{`Notes(${rowData.relatedNotes.length})`}</span>
				</Button>
			);
		}
	};

	const componentTemplate = (rowData) => {
		const componentDisplayValue = getComponentLabel(rowData[objectField] || {});
		return (
			<>
				<FormattingHtml
					className={`overflow-hidden text-overflow-ellipsis component_${rowData.id}`}
					html={componentDisplayValue}
				/>
				<Tooltip target={`.component_${rowData.id}`}>
					<FormattingHtml html={componentDisplayValue} />
				</Tooltip>
			</>
		);
	};

	// One SO term per line, as its name and curie
	const componentTypesTemplate = (rowData) => (
		<ObjectListTemplate list={rowData.componentTypes} stringTemplate={ontologyTermLabel} />
	);

	let headerGroup = (
		<ColumnGroup>
			<Row>
				<Column header="Relation" />
				<Column header="Component" />
				<Column header="Component Types" hidden={!showComponentTypes} />
				<Column header="RelatedNotes" hidden={!showNotesAndEvidence} />
				<Column header="Evidence" hidden={!showNotesAndEvidence} />
				<Column header="Updated By" />
				<Column header="Date Updated" />
				<Column header="Created By" />
				<Column header="Date Created" />
				<Column header="Internal" />
				<Column header="Obsolete" />
			</Row>
		</ColumnGroup>
	);

	return (
		<>
			<div>
				<Dialog visible={dialog} className="w-8" modal onHide={hideDialog} closable={true} onShow={showDialogHandler}>
					<h3>{title}</h3>
					<DataTable
						value={localComponents}
						dataKey="dataKey"
						showGridlines
						editMode="row"
						headerColumnGroup={headerGroup}
						ref={tableRef}
					>
						<Column field="relation.name" header="Relation" headerClassName="surface-0" />
						<Column
							field={`${objectField}.primaryExternalId`}
							header="Component"
							headerClassName="surface-0"
							body={componentTemplate}
						/>
						<Column
							field="componentTypes"
							header="Component Types"
							headerClassName="surface-0"
							body={componentTypesTemplate}
							hidden={!showComponentTypes}
						/>
						<Column
							field="relatedNotes.freeText"
							header="Related Notes"
							headerClassName="surface-0"
							body={relatedNotesTemplate}
							hidden={!showNotesAndEvidence}
						/>
						<Column
							field="evidence.curie"
							header="Evidence"
							headerClassName="surface-0"
							body={(rowData) => <StringListTemplate list={getRefStrings(rowData.evidence)} />}
							hidden={!showNotesAndEvidence}
						/>
						<Column field="updatedBy.uniqueId" header="Updated By" headerClassName="surface-0" />
						<Column field="dateUpdated" header="Date Updated" headerClassName="surface-0" />
						<Column field="createdBy.uniqueId" header="Created By" headerClassName="surface-0" />
						<Column field="dateCreated" header="Date Created" headerClassName="surface-0" />
						<Column field="internal" header="Internal" body={internalTemplate} headerClassName="surface-0" />
						<Column field="obsolete" header="Obsolete" body={obsoleteTemplate} headerClassName="surface-0" />
					</DataTable>
				</Dialog>
			</div>
			<RelatedNotesReadOnlyDialog
				originalRelatedNotesData={relatedNotesData}
				setOriginalRelatedNotesData={setRelatedNotesData}
			/>
		</>
	);
};
