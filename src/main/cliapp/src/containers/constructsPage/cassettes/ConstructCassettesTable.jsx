import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { ColumnGroup } from 'primereact/columngroup';
import { Row } from 'primereact/row';
import { EntityDetailsAction } from '../../../components/Actions/EntityDetailsAction';
import { DeleteAction } from '../../../components/Actions/DeletionAction';
import { IdTemplate } from '../../../components/Templates/IdTemplate';
import { BooleanTemplate } from '../../../components/Templates/BooleanTemplate';
import { StringTemplate } from '../../../components/Templates/StringTemplate';
import { StringListTemplate } from '../../../components/Templates/StringListTemplate';
import { TextDialogTemplate } from '../../../components/Templates/dialog/TextDialogTemplate';
import { ListDialogTemplate } from '../../../components/Templates/dialog/ListDialogTemplate';
import { CountDialogTemplate } from '../../../components/Templates/dialog/CountDialogTemplate';
import { RelatedNotesReadOnlyDialog } from '../../../components/RelatedNotesReadOnlyDialog';
import { SymbolReadOnlyDialog } from '../../nameSlotAnnotations/dialogs/SymbolReadOnlyDialog';
import { FullNameReadOnlyDialog } from '../../nameSlotAnnotations/dialogs/FullNameReadOnlyDialog';
import { SynonymsReadOnlyDialog } from '../../nameSlotAnnotations/dialogs/SynonymsReadOnlyDialog';
import { ComponentsDialog } from '../ComponentsDialog';
import { GenomicComponentsDialog } from '../GenomicComponentsDialog';
import { StrComponentsDialog } from '../../cassettesPage/StrComponentsDialog';
import { ControlledVocabularyTableEditor } from '../../../components/Editors/dropdown/vocabulary/ControlledVocabularyTableEditor';
import { AutocompleteSingleTableEditor } from '../../../components/Editors/autocomplete/base/AutocompleteSingleTableEditor';
import { KEEP_ROWS_IN_EDIT_MODE } from '../../../utils/rows';
import { cassetteSearchConfig } from '../CassettesEditDialog';
import {
	relationName,
	genomicEntityLabel,
	transgenicToolLabel,
	transgenicToolDisplayValue,
	useStrings,
	strAssociationText,
} from '../../cassettesPage/utils';
import { SearchService } from '../../../service/SearchService';
import { Endpoints } from '../../../constants/Endpoints';
import { getIdentifier, getRefStrings } from '../../../utils/utils';
import { cassetteDisplayValue, constructCassettesFilter } from '../utils';

const OBJECT_FIELD = 'constructCassetteAssociationObject';

const closed = { dialog: false };

/**
 * The cassettes of a construct, one row per construct cassette association: the association's relation, the
 * cassette's own fields, then the association's notes, evidence and audit fields. A construct holds its cassettes
 * without their lists, so the cassettes are searched for and their stored records shown, falling back to the
 * cassette the association holds while the search runs. Text typed in a new row's autosuggest is no cassette yet, so
 * its cassette columns stay empty until a suggestion is picked.
 *
 * Given a `deletionHandler`, each row links to its cassette's page and can be removed, which removes the association
 * and leaves the cassette alone, and a row not yet saved picks its relation and its cassette in the table. Its
 * editors need a TableEditorProvider around the table.
 *
 * @param {Object} props
 * @param {Object[]} props.associations - the construct cassette associations, each with its `dataKey` when editable
 * @param {Function} [props.deletionHandler] - takes the event and the `dataKey` of the row to remove; without it the
 *   table is read only and offers no actions
 * @param {Object[]} [props.relationTerms] - the relations a new row can pick from
 */
export const ConstructCassettesTable = ({ associations, deletionHandler, relationTerms }) => {
	const isEditable = !!deletionHandler;
	const [symbolData, setSymbolData] = useState(closed);
	const [fullNameData, setFullNameData] = useState(closed);
	const [synonymsData, setSynonymsData] = useState(closed);
	const [componentsData, setComponentsData] = useState(closed);
	const [genomicEntityComponentsData, setGenomicEntityComponentsData] = useState(closed);
	const [transgenicToolComponentsData, setTransgenicToolComponentsData] = useState(closed);
	const [strComponentsData, setStrComponentsData] = useState(closed);
	const [relatedNotesData, setRelatedNotesData] = useState(closed);

	const fixedFilters = constructCassettesFilter(associations);
	const cassetteCount = fixedFilters?.constructCassettesFilter.id.queryString.split(' ').length ?? 0;
	const { data: searchResult } = useQuery({
		queryKey: ['constructCassettes', fixedFilters],
		queryFn: () => new SearchService().search(Endpoints.Entity.CASSETTE, cassetteCount, 0, [], fixedFilters),
		enabled: !!fixedFilters,
		refetchOnWindowFocus: false,
	});

	const rows = useMemo(() => {
		const cassettesById = new Map((searchResult?.results || []).map((cassette) => [cassette.id, cassette]));
		return (associations || []).map((association, index) => ({
			...association,
			cassette:
				cassettesById.get(association?.[OBJECT_FIELD]?.id) ??
				(association?.[OBJECT_FIELD]?.id ? association[OBJECT_FIELD] : {}),
			rowKey: association?.dataKey ?? association?.id ?? `new-${index}`,
		}));
	}, [associations, searchResult]);

	const currentRow = (rowData) => rows.find((row) => row.rowKey === rowData?.rowKey) ?? rowData;

	const editingRows = useMemo(
		() => (isEditable ? Object.fromEntries(rows.filter((row) => !row.id).map((row) => [row.rowKey, true])) : {}),
		[isEditable, rows]
	);

	const open = (setData, key) => (value) => setData({ [key]: value, dialog: true, isInEdit: false });

	const cassetteColumns = [
		{ key: 'curie', header: 'Curie', body: (cassette) => <IdTemplate id={cassette.curie} /> },
		{
			key: 'primaryExternalId',
			header: 'Primary External ID',
			body: (cassette) => <IdTemplate id={cassette.primaryExternalId} />,
		},
		{ key: 'modInternalId', header: 'MOD Internal ID', body: (cassette) => <IdTemplate id={cassette.modInternalId} /> },
		{
			key: 'cassetteSymbol',
			header: 'Symbol',
			body: (cassette) => (
				<TextDialogTemplate
					entity={cassette.cassetteSymbol}
					handleOpen={(symbol) => open(setSymbolData, 'originalSymbols')([symbol])}
					text={cassette.cassetteSymbol?.displayText}
					underline={false}
				/>
			),
			editor: (editorOptions) => (
				<AutocompleteSingleTableEditor
					editorOptions={editorOptions}
					field={OBJECT_FIELD}
					subField="primaryExternalId"
					toDisplay={(entity) => (entity?.id ? cassetteDisplayValue(entity) : entity?.primaryExternalId ?? '')}
					{...cassetteSearchConfig}
				/>
			),
		},
		{
			key: 'cassetteFullName',
			header: 'Name',
			body: (cassette) => (
				<TextDialogTemplate
					entity={cassette.cassetteFullName}
					handleOpen={(fullName) => open(setFullNameData, 'originalFullNames')([fullName])}
					text={cassette.cassetteFullName?.displayText}
					underline={false}
				/>
			),
		},
		{
			key: 'cassetteSynonyms',
			header: 'Synonyms',
			body: (cassette) => (
				<ListDialogTemplate
					entities={cassette.cassetteSynonyms}
					handleOpen={open(setSynonymsData, 'originalSynonyms')}
					getTextField={(synonym) => synonym?.displayText}
					underline={false}
				/>
			),
		},
		{
			key: 'secondaryIdentifiers',
			header: 'Secondary IDs',
			body: (cassette) => <StringListTemplate list={cassette.secondaryIdentifiers} />,
		},
		{
			key: 'cassetteComponents',
			header: 'Free Text Components',
			body: (cassette) => (
				<ListDialogTemplate
					entities={cassette.cassetteComponents}
					handleOpen={open(setComponentsData, 'originalComponents')}
					getTextField={(component) => relationName(component) + ': ' + component.componentSymbol}
				/>
			),
		},
		{
			key: 'cassetteGenomicEntityAssociations',
			header: 'Genomic Entity Components',
			body: (cassette) => (
				<ListDialogTemplate
					entities={cassette.cassetteGenomicEntityAssociations}
					handleOpen={open(setGenomicEntityComponentsData, 'originalComponents')}
					getTextField={(component) =>
						relationName(component) + ': ' + genomicEntityLabel(component?.cassetteGenomicEntityAssociationObject)
					}
				/>
			),
		},
		{
			key: 'cassetteTransgenicToolAssociations',
			header: 'Transgenic Tool Components',
			body: (cassette) => (
				<ListDialogTemplate
					entities={cassette.cassetteTransgenicToolAssociations}
					handleOpen={open(setTransgenicToolComponentsData, 'originalComponents')}
					getTextField={(component) =>
						relationName(component) + ': ' + transgenicToolLabel(component?.cassetteTransgenicToolAssociationObject)
					}
				/>
			),
		},
		{
			key: 'cassetteStrAssociations',
			header: 'Sequence Targeting Reagent Components',
			body: (cassette) => (
				<ListDialogTemplate
					entities={cassette.cassetteStrAssociations}
					handleOpen={open(setStrComponentsData, 'originalComponents')}
					getTextField={strAssociationText}
				/>
			),
		},
		{
			key: 'cassetteUses',
			header: 'Uses',
			body: (cassette) => <StringListTemplate list={useStrings(cassette.cassetteUses)} />,
		},
	];

	const relationColumns = [
		{
			key: 'relation',
			header: 'Relation',
			body: (association) => <StringTemplate string={association.relation?.name} />,
			editor: (editorOptions) => (
				<ControlledVocabularyTableEditor
					editorOptions={editorOptions}
					field="relation"
					options={relationTerms}
					dataKey="id"
					showClear={false}
				/>
			),
		},
	];

	const associationColumns = [
		{
			key: 'relatedNotes',
			header: 'Notes',
			body: (association) => (
				<CountDialogTemplate
					entities={association.relatedNotes}
					handleOpen={open(setRelatedNotesData, 'originalRelatedNotes')}
					text="Notes"
				/>
			),
		},
		{
			key: 'evidence',
			header: 'Evidence',
			body: (association) => <StringListTemplate list={getRefStrings(association.evidence)} />,
		},
		{
			key: 'updatedBy',
			header: 'Updated By',
			body: (association) => <StringTemplate string={association.updatedBy?.uniqueId} />,
		},
		{
			key: 'dateUpdated',
			header: 'Date Updated',
			body: (association) => <StringTemplate string={association.dateUpdated} />,
		},
		{
			key: 'createdBy',
			header: 'Created By',
			body: (association) => <StringTemplate string={association.createdBy?.uniqueId} />,
		},
		{
			key: 'dateCreated',
			header: 'Date Created',
			body: (association) => <StringTemplate string={association.dateCreated} />,
		},
		{
			key: 'internal',
			header: 'Internal',
			body: (association) => <BooleanTemplate value={association.internal} />,
		},
		{
			key: 'obsolete',
			header: 'Obsolete',
			body: (association) => <BooleanTemplate value={association.obsolete} />,
		},
	];

	const groups = [
		{
			key: 'association-relation',
			label: 'Construct–Cassette Association',
			prefix: 'Association',
			source: 'association',
			columns: relationColumns,
		},
		{ key: 'cassette', label: 'Cassette', prefix: 'Cassette', source: 'cassette', columns: cassetteColumns },
		{
			key: 'association',
			label: 'Construct–Cassette Association',
			prefix: 'Association',
			source: 'association',
			columns: associationColumns,
		},
	];

	const groupBorder = (groupIndex, columnIndex) =>
		groupIndex > 0 && columnIndex === 0 ? 'border-left-3 surface-border' : '';

	const actionsTemplate = (row) => (
		<div className="flex align-items-center justify-content-center gap-2">
			{row.id && <EntityDetailsAction endpoint={Endpoints.Entity.CASSETTE} identifier={getIdentifier(row.cassette)} />}
			<DeleteAction deletionHandler={deletionHandler} id={row.dataKey} />
		</div>
	);

	const headerGroup = (
		<ColumnGroup>
			<Row>
				{isEditable && <Column header="Actions" rowSpan={2} headerClassName="surface-0" />}
				{groups.map((group, groupIndex) => (
					<Column
						key={group.key}
						header={group.label}
						colSpan={group.columns.length}
						headerClassName={`surface-0 ${groupBorder(groupIndex, 0)}`}
					/>
				))}
			</Row>
			<Row>
				{groups.flatMap((group, groupIndex) =>
					group.columns.map((column, columnIndex) => (
						<Column
							key={`${group.key}-${column.key}`}
							header={`${group.prefix} ${column.header}`}
							headerClassName={`surface-0 ${groupBorder(groupIndex, columnIndex)}`}
						/>
					))
				)}
			</Row>
		</ColumnGroup>
	);

	return (
		<>
			<DataTable
				value={rows}
				dataKey="rowKey"
				headerColumnGroup={headerGroup}
				showGridlines
				scrollable
				size="small"
				emptyMessage="No cassettes"
				editMode={isEditable ? 'row' : undefined}
				editingRows={editingRows}
				onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
				cellMemo={false}
			>
				{isEditable && (
					<Column
						body={actionsTemplate}
						editor={(editorOptions) => actionsTemplate(currentRow(editorOptions.rowData))}
						className="text-center"
					/>
				)}
				{groups.flatMap((group, groupIndex) =>
					group.columns.map((column, columnIndex) => (
						<Column
							key={`${group.key}-${column.key}`}
							body={(row) => column.body(group.source === 'cassette' ? row.cassette : row)}
							editor={
								isEditable
									? column.editor ??
										((editorOptions) => {
											const row = currentRow(editorOptions.rowData);
											return column.body(group.source === 'cassette' ? row.cassette : row);
										})
									: undefined
							}
							className={groupBorder(groupIndex, columnIndex)}
						/>
					))
				)}
			</DataTable>
			<SymbolReadOnlyDialog originalSymbolData={symbolData} setOriginalSymbolData={setSymbolData} />
			<FullNameReadOnlyDialog originalFullNameData={fullNameData} setOriginalFullNameData={setFullNameData} />
			<SynonymsReadOnlyDialog originalSynonymsData={synonymsData} setOriginalSynonymsData={setSynonymsData} />
			<ComponentsDialog originalComponentsData={componentsData} setOriginalComponentsData={setComponentsData} />
			<GenomicComponentsDialog
				originalComponentsData={genomicEntityComponentsData}
				setOriginalComponentsData={setGenomicEntityComponentsData}
				objectField="cassetteGenomicEntityAssociationObject"
				title="Genomic Entity Components"
				showComponentTypes
			/>
			<GenomicComponentsDialog
				originalComponentsData={transgenicToolComponentsData}
				setOriginalComponentsData={setTransgenicToolComponentsData}
				objectField="cassetteTransgenicToolAssociationObject"
				title="Transgenic Tool Components"
				getComponentLabel={transgenicToolDisplayValue}
			/>
			<StrComponentsDialog strComponentsData={strComponentsData} setStrComponentsData={setStrComponentsData} />
			<RelatedNotesReadOnlyDialog
				originalRelatedNotesData={relatedNotesData}
				setOriginalRelatedNotesData={setRelatedNotesData}
			/>
		</>
	);
};
