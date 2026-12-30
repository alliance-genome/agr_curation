import React, { useCallback, useRef, useState, useMemo } from 'react';
import { useMutation } from '@tanstack/react-query';
import { GenericDataTable } from '../../components/GenericDataTable/GenericDataTable';
import { Toast } from 'primereact/toast';
import { getDefaultTableState } from '../../service/TableStateService';
import { FILTER_CONFIGS } from '../../constants/FilterFields';
import { useGetTableData } from '../../service/useGetTableData';
import { useGetUserSettings } from '../../service/useGetUserSettings';
import { RelatedNotesReadOnlyDialog } from '../../components/RelatedNotesReadOnlyDialog';
import { RelatedNotesEditDialog } from '../../components/RelatedNotesEditDialog';
import { CrossReferencesEditDialog } from '../../components/crossReferences/CrossReferencesEditDialog';
import { PlainSynonymsEditDialog } from './PlainSynonymsEditDialog';
import { NewStrButton, useOpenStrCreatePage } from './NewStrButton';
import { DialogTriggerTableEditor } from '../../components/Editors/dialog/DialogTriggerTableEditor';
import { InputTextTableEditor } from '../../components/Editors/text/InputTextTableEditor';
import { StringListTableEditor } from '../../components/Editors/text/StringListTableEditor';
import { StrTypeTableEditor } from '../../components/Editors/autocomplete/strType/StrTypeTableEditor';
import { TaxonTableEditor } from '../../components/Editors/autocomplete/taxon/TaxonTableEditor';
import { ReferencesTableEditor } from '../../components/Editors/autocomplete/references/ReferencesTableEditor';
import { BooleanTableEditor } from '../../components/Editors/dropdown/boolean/BooleanTableEditor';
import { SearchService } from '../../service/SearchService';
import { SequenceTargetingReagentService } from '../../service/SequenceTargetingReagentService';
import { Endpoints } from '../../constants/Endpoints';
import { getDetailIdentifier } from '../../utils/utils';
import { TargetedGenesDialog } from './TargetedGenesDialog';
import { TargetedGenesEditDialog } from './TargetedGenesEditDialog';
import { strCells } from './strCells';
import { buildStrRowPayload, summarizeTargetedGenes } from './utils';

/**
 * The table of sequence targeting reagents, whose rows can be edited. A row's save writes the STR and its lists; its
 * targeted genes are saved by their own pop-up.
 *
 * @returns {JSX.Element}
 */
export const SequenceTargetingReagentsTable = () => {
	const toast_topleft = useRef(null);
	const toast_topright = useRef(null);

	const [targetedGenesData, setTargetedGenesData] = useState({ dialog: false });

	const [relatedNotesData, setRelatedNotesData] = useState({
		originalRelatedNotes: [],
		dialog: false,
		isInEdit: false,
	});

	const [synonymsData, setSynonymsData] = useState({ dialog: false });
	const [crossReferencesData, setCrossReferencesData] = useState({ dialog: false });
	const [targetedGenesEditData, setTargetedGenesEditData] = useState({ dialog: false });
	// The targeted genes as last saved since the rows were loaded, by STR id. A row that is cancelled goes back
	// to how it was loaded, but these are already stored, so their column shows them instead of the row's own.
	const savedTargetedGenes = useRef(new Map());

	const [errorMessages, setErrorMessages] = useState({});
	const [totalRecords, setTotalRecords] = useState(0);
	const [sequenceTargetingReagents, setSequenceTargetingReagents] = useState([]);

	const searchService = new SearchService();
	const strService = useMemo(() => new SequenceTargetingReagentService(), []);

	const mutation = useMutation({
		mutationFn: (updatedStr) => strService.saveSequenceTargetingReagent(buildStrRowPayload(updatedStr)),
		onMutate: (updatedStr) => ({ genesBeforeSave: savedTargetedGenes.current.get(updatedStr.id) }),
		// The saved STR comes back with its targeted genes. They are kept here because the table only puts the returned
		// STR in its row for the latest save, not for one still running when another row is saved. Genes that their
		// pop-up saved while the row's save was running are newer than the returned ones, so they stay.
		onSuccess: (response, updatedStr, { genesBeforeSave }) => {
			const savedStr = response?.data?.entity;
			if (!savedStr || savedTargetedGenes.current.get(updatedStr.id) !== genesBeforeSave) return;
			const { targetedGenesPreview, targetedGeneCount } = savedStr;
			savedTargetedGenes.current.set(updatedStr.id, { targetedGenesPreview, targetedGeneCount });
		},
	});

	const showLoadedStrs = useCallback((loadedStrs) => {
		savedTargetedGenes.current.clear();
		setSequenceTargetingReagents(loadedStrs);
	}, []);

	const withSavedTargetedGenes = (str) => ({ ...str, ...savedTargetedGenes.current.get(str.id) });

	const handleRelatedNotesOpen = (relatedNotes) => {
		setRelatedNotesData({ originalRelatedNotes: relatedNotes, dialog: true, isInEdit: false });
	};

	const handleTargetedGenesOpen = (sequenceTargetingReagent) => {
		setTargetedGenesData({ sequenceTargetingReagent, dialog: true });
	};

	// The pop-ups opened from a row in edit mode; they write back through the row's editorCallback
	const openInEdit = (setData, originalKey, field) => (event, editorOptions, isInEdit) => {
		setData({
			[originalKey]: editorOptions.rowData[field],
			dialog: true,
			isInEdit,
			rowIndex: editorOptions.rowIndex,
			mainRowProps: editorOptions,
		});
	};
	const handleSynonymsOpenInEdit = openInEdit(setSynonymsData, 'originalSynonyms', 'synonyms');
	const handleCrossReferencesOpenInEdit = openInEdit(
		setCrossReferencesData,
		'originalCrossReferences',
		'crossReferences'
	);
	const handleRelatedNotesOpenInEdit = openInEdit(setRelatedNotesData, 'originalRelatedNotes', 'relatedNotes');
	const handleTargetedGenesOpenInEdit = (event, editorOptions) => {
		event.preventDefault();
		setTargetedGenesEditData({
			dialog: true,
			sequenceTargetingReagentId: editorOptions.rowData.id,
			mainRowProps: editorOptions,
		});
	};

	const handleTargetedGenesSaved = (sequenceTargetingReagentId, associations) => {
		const summary = summarizeTargetedGenes(associations);
		savedTargetedGenes.current.set(sequenceTargetingReagentId, summary);
		targetedGenesEditData.mainRowProps.editorCallback(summary.targetedGenesPreview);
	};

	// The trigger, in the row editor, for a pop-up editing a list
	const listEditor = (editorOptions, { field, count, onOpenInEdit, label, addText, tooltipMessage }) => (
		<DialogTriggerTableEditor
			editorOptions={editorOptions}
			onOpenInEdit={onOpenInEdit}
			errorField={field}
			displayText={count ? `${label}(${count}) ` : null}
			addText={addText}
			tooltipObject="STR"
			tooltipMessage={tooltipMessage}
		/>
	);

	// The cells are shared with the Cassettes table's STR Components pop-up
	const cells = strCells({ handleTargetedGenesOpen, handleRelatedNotesOpen });

	const columns = useMemo(
		() => [
			{
				field: 'curie',
				header: 'Curie',
				sortable: true,
				body: cells.curie,
				filterConfig: FILTER_CONFIGS.curieFilterConfig,
			},
			{
				field: 'primaryExternalId',
				header: 'Primary External ID',
				sortable: true,
				body: cells.primaryExternalId,
				filterConfig: FILTER_CONFIGS.primaryExternalIdFilterConfig,
			},
			{
				field: 'modInternalId',
				header: 'MOD Internal ID',
				sortable: true,
				body: cells.modInternalId,
				filterConfig: FILTER_CONFIGS.modInternalIdFilterConfig,
			},
			{
				field: 'name',
				header: 'Name',
				sortable: true,
				body: cells.name,
				filterConfig: FILTER_CONFIGS.nameFilterConfig,
				editor: (editorOptions) => <InputTextTableEditor editorOptions={editorOptions} field="name" />,
			},
			{
				field: 'strType',
				columnKey: 'strType.name',
				header: 'STR Type',
				sortable: true,
				body: cells.strType,
				filterConfig: FILTER_CONFIGS.strTypeFilterConfig,
				editor: (editorOptions) => <StrTypeTableEditor editorOptions={editorOptions} />,
			},
			{
				field: 'synonyms',
				header: 'Synonyms',
				sortable: true,
				body: cells.synonyms,
				filterConfig: FILTER_CONFIGS.synonymsFilterConfig,
				editor: (editorOptions) =>
					listEditor(editorOptions, {
						field: 'synonyms',
						count: editorOptions.rowData.synonyms?.length,
						onOpenInEdit: handleSynonymsOpenInEdit,
						label: 'Synonyms',
						addText: 'Add Synonym',
					}),
			},
			{
				field: 'secondaryIdentifiers',
				header: 'Secondary IDs',
				sortable: true,
				body: cells.secondaryIdentifiers,
				filterConfig: FILTER_CONFIGS.secondaryIdentifiersFilterConfig,
				editor: (editorOptions) => <StringListTableEditor editorOptions={editorOptions} field="secondaryIdentifiers" />,
			},
			{
				field: 'crossReferences',
				columnKey: 'crossReferences.displayName',
				header: 'Cross References',
				sortable: true,
				body: cells.crossReferences,
				filterConfig: FILTER_CONFIGS.crossReferencesFilterConfig,
				editor: (editorOptions) =>
					listEditor(editorOptions, {
						field: 'crossReferences',
						count: editorOptions.rowData.crossReferences?.length,
						onOpenInEdit: handleCrossReferencesOpenInEdit,
						label: 'Cross References',
						addText: 'Add Cross Reference',
					}),
			},
			{
				field: 'taxon',
				columnKey: 'taxon.name',
				header: 'Taxon',
				sortable: true,
				body: cells.taxon,
				filterConfig: FILTER_CONFIGS.taxonFilterConfig,
				editor: (editorOptions) => <TaxonTableEditor editorOptions={editorOptions} />,
			},
			{
				// The row holds the first few targeted genes, which their pop-up replaces once it has saved them
				field: 'targetedGenesPreview',
				columnKey:
					'sequenceTargetingReagentGeneAssociations.sequenceTargetingReagentGeneAssociationObject.geneSymbol.formatText',
				header: 'Targeted Genes',
				sortable: true,
				body: (str) => cells.targetedGenes(withSavedTargetedGenes(str)),
				filterConfig: FILTER_CONFIGS.sequenceTargetingReagentTargetedGenesFilterConfig,
				editor: (editorOptions) =>
					listEditor(editorOptions, {
						field: 'targetedGenesPreview',
						count: withSavedTargetedGenes(editorOptions.rowData).targetedGeneCount,
						onOpenInEdit: handleTargetedGenesOpenInEdit,
						label: 'Targeted Genes',
						addText: 'Add Targeted Gene',
						tooltipMessage: 'Targeted genes are saved to the database by their own pop-up, not with the STR.',
					}),
			},
			{
				field: 'relatedNotes',
				columnKey: 'relatedNotes.freeText',
				header: 'Related Notes',
				sortable: false,
				body: cells.relatedNotes,
				filterConfig: FILTER_CONFIGS.relatedNotesFilterConfig,
				editor: (editorOptions) =>
					listEditor(editorOptions, {
						field: 'relatedNotes',
						count: editorOptions.rowData.relatedNotes?.length,
						onOpenInEdit: handleRelatedNotesOpenInEdit,
						label: 'Notes',
						addText: 'Add Note',
					}),
			},
			{
				field: 'references',
				columnKey: 'references.primaryCrossReferenceCurie',
				header: 'References',
				sortable: true,
				body: cells.references,
				filterConfig: FILTER_CONFIGS.referencesFilterConfig,
				editor: (editorOptions) => <ReferencesTableEditor editorOptions={editorOptions} />,
			},
			{
				field: 'dataProvider.abbreviation',
				header: 'Data Provider',
				sortable: true,
				filterConfig: FILTER_CONFIGS.sequenceTargetingReagentDataProviderFilterConfig,
			},
			{
				field: 'updatedBy.uniqueId',
				header: 'Updated By',
				sortable: true,
				body: cells.updatedBy,
				filterConfig: FILTER_CONFIGS.updatedByFilterConfig,
			},
			{
				field: 'dateUpdated',
				header: 'Date Updated',
				sortable: true,
				body: cells.dateUpdated,
				filterConfig: FILTER_CONFIGS.dateUpdatedFilterConfig,
			},
			{
				field: 'createdBy.uniqueId',
				header: 'Created By',
				sortable: true,
				body: cells.createdBy,
				filterConfig: FILTER_CONFIGS.createdByFilterConfig,
			},
			{
				field: 'dateCreated',
				header: 'Date Created',
				sortable: true,
				body: cells.dateCreated,
				filterConfig: FILTER_CONFIGS.dateCreatedFilterConfig,
			},
			{
				field: 'internal',
				header: 'Internal',
				body: cells.internal,
				filterConfig: FILTER_CONFIGS.internalFilterConfig,
				sortable: true,
				editor: (editorOptions) => <BooleanTableEditor editorOptions={editorOptions} field="internal" />,
			},
			{
				field: 'obsolete',
				header: 'Obsolete',
				body: cells.obsolete,
				filterConfig: FILTER_CONFIGS.obsoleteFilterConfig,
				sortable: true,
				editor: (editorOptions) => <BooleanTableEditor editorOptions={editorOptions} field="obsolete" />,
			},
		],
		// eslint-disable-next-line react-hooks/exhaustive-deps
		[]
	);

	const DEFAULT_COLUMN_WIDTH = 10;
	const SEARCH_ENDPOINT = Endpoints.Entity.SEQUENCE_TARGETING_REAGENT;

	const initialTableState = useMemo(
		() => getDefaultTableState('SequenceTargetingReagents', columns, DEFAULT_COLUMN_WIDTH),
		[columns]
	);

	const { settings: tableState, mutate: setTableState } = useGetUserSettings(
		initialTableState.tableSettingsKeyName,
		initialTableState
	);

	const { isFetching, isLoading } = useGetTableData({
		tableState,
		endpoint: SEARCH_ENDPOINT,
		setEntities: showLoadedStrs,
		setTotalRecords,
		toast_topleft,
		searchService,
	});

	const openStrCreatePage = useOpenStrCreatePage();

	const handleDuplication = (str) => {
		const identifier = getDetailIdentifier(str);
		if (!identifier) {
			toast_topleft.current.show({
				life: 7000,
				severity: 'error',
				summary: 'STR not cloned: ',
				detail: `${str.name} has no identifier, so it can't be copied`,
				sticky: false,
			});
			return;
		}
		openStrCreatePage(identifier);
	};

	const headerButtons = (disabled = false) => (
		<>
			<NewStrButton disabled={disabled} />
			&nbsp;&nbsp;
		</>
	);

	return (
		<>
			<div className="card">
				<Toast ref={toast_topleft} position="top-left" />
				<Toast ref={toast_topright} position="top-right" />
				<GenericDataTable
					dataKey="id"
					endpoint={SEARCH_ENDPOINT}
					tableName="Sequence Targeting Reagents"
					headerButtons={headerButtons}
					entities={sequenceTargetingReagents}
					setEntities={setSequenceTargetingReagents}
					totalRecords={totalRecords}
					setTotalRecords={setTotalRecords}
					tableState={tableState}
					setTableState={setTableState}
					columns={columns}
					isEditable={true}
					mutation={mutation}
					deletionEnabled={true}
					deletionMethod={(str) => strService.deleteSequenceTargetingReagent(str)}
					deprecateOption={true}
					duplicationEnabled={true}
					handleDuplication={handleDuplication}
					hasDetails={true}
					detailsEndpoint="sequencetargetingreagent"
					toasts={{ toast_topleft, toast_topright }}
					errorObject={{ errorMessages, setErrorMessages }}
					defaultColumnWidth={DEFAULT_COLUMN_WIDTH}
					fetching={isFetching || isLoading}
				/>
			</div>
			<TargetedGenesDialog targetedGenesData={targetedGenesData} setTargetedGenesData={setTargetedGenesData} />
			<TargetedGenesEditDialog
				data={targetedGenesEditData}
				setData={setTargetedGenesEditData}
				onSaved={handleTargetedGenesSaved}
			/>
			<PlainSynonymsEditDialog
				originalSynonymsData={synonymsData}
				setOriginalSynonymsData={setSynonymsData}
				errorMessagesMainRow={errorMessages}
				setErrorMessagesMainRow={setErrorMessages}
			/>
			<CrossReferencesEditDialog
				originalCrossReferencesData={crossReferencesData}
				setOriginalCrossReferencesData={setCrossReferencesData}
				errorMessagesMainRow={errorMessages}
				setErrorMessagesMainRow={setErrorMessages}
			/>
			<RelatedNotesEditDialog
				originalRelatedNotesData={relatedNotesData}
				setOriginalRelatedNotesData={setRelatedNotesData}
				errorMessagesMainRow={errorMessages}
				setErrorMessagesMainRow={setErrorMessages}
				noteTypeVocabularyTermSet="str_note_type"
			/>
			<RelatedNotesReadOnlyDialog
				originalRelatedNotesData={relatedNotesData}
				setOriginalRelatedNotesData={setRelatedNotesData}
			/>
		</>
	);
};
