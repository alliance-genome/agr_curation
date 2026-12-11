import { useRef, useState } from 'react';
import { Dialog } from 'primereact/dialog';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { DeleteAction } from '../../../components/Actions/DeletionAction';
import { ValidationService } from '../../../service/ValidationService';
import { useVocabularyTermSetService } from '../../../service/useVocabularyTermSetService';
import { KEEP_ROWS_IN_EDIT_MODE, addDataKey } from '../../../utils/rows';
import { TableEditorProvider } from '../../../components/Editors/fields/TableEditorContext';
import { useLocalRowsStrategy } from '../../../components/Editors/fields/strategies/useLocalRowsStrategy';
import { ControlledVocabularyTableEditor } from '../../../components/Editors/dropdown/vocabulary/ControlledVocabularyTableEditor';
import { AutocompleteSingleTableEditor } from '../../../components/Editors/autocomplete/base/AutocompleteSingleTableEditor';
import { BooleanTableEditor } from '../../../components/Editors/dropdown/boolean/BooleanTableEditor';
import {
	strSearchConfig,
	strSuggestionLabel,
} from '../../../components/Editors/autocomplete/sequenceTargetingReagent/utils';
import { Endpoints } from '../../../constants/Endpoints';
import { markPendingEdits } from '../../../utils/pendingEdits';
import { STR_ASSOCIATION_COLUMNS } from './strAssociationColumns';

const FIELD = 'agmSequenceTargetingReagentAssociations';
const OBJECT_FIELD = 'agmSequenceTargetingReagentAssociationObject';
const DUPLICATE_MESSAGE = 'Duplicate entries found';
// Shown on the STR when the API rejects a row without naming a field
const INVALID_MESSAGE = 'Not a valid entry';

// The association as validated: its audit fields are set by the API, not sent to it
const withoutAuditFields = ({ createdBy, updatedBy, dateCreated, dateUpdated, ...association }) => association;

/**
 * Flags each row that repeats another row's relation and STR. Stored rows are kept ahead of new ones, so when a new
 * row repeats a stored one, the new row is the one flagged.
 *
 * @param {Object[]} rows the rows that passed validation, each with its `dataKey`
 * @param {Object} rowErrors errors keyed by `dataKey`, to which the duplicate errors are added
 */
const flagDuplicates = (rows, rowErrors) => {
	const seen = new Set();
	const storedFirst = [...rows.filter((row) => row.id), ...rows.filter((row) => !row.id)];
	for (const row of storedFirst) {
		const identity = `${row.relation?.id}|${row[OBJECT_FIELD]?.id}`;
		if (seen.has(identity)) {
			rowErrors[row.dataKey] = { [OBJECT_FIELD]: { severity: 'error', message: DUPLICATE_MESSAGE } };
		}
		seen.add(identity);
	}
};

const editors = (relationTerms) => ({
	relation: (editorOptions) => (
		<ControlledVocabularyTableEditor
			editorOptions={editorOptions}
			field="relation"
			options={relationTerms}
			dataKey="id"
			showClear={false}
		/>
	),
	[OBJECT_FIELD]: (editorOptions) => (
		<AutocompleteSingleTableEditor
			editorOptions={editorOptions}
			field={OBJECT_FIELD}
			subField="primaryExternalId"
			// A typed STR has no id, and shows what was typed
			toDisplay={(str) => (str?.id ? strSuggestionLabel(str) : str?.primaryExternalId ?? '')}
			{...strSearchConfig}
		/>
	),
	internal: (editorOptions) => <BooleanTableEditor editorOptions={editorOptions} field="internal" />,
	obsolete: (editorOptions) => <BooleanTableEditor editorOptions={editorOptions} field="obsolete" />,
});

/**
 * The AGMs table's Associated STRs pop-up in row edit mode. Every row's relation, STR, internal and obsolete can be
 * edited, rows can be added and deleted, and the audit fields are shown read only. Keep Edits checks each row against
 * the API and the rows against each other (one row per relation and STR), shows the errors on their rows, and once
 * all rows pass hands them to the AGMs table's row editor, to be saved with the row.
 *
 * @param {Object} props
 * @param {Object} props.originalAssociatedSTRsData - `originalAssociatedSTRs` (the row's associations), `dialog`
 *   (open), `isInEdit` (opened from the row editor), `rowIndex` and `mainRowProps` (the row's editor options)
 * @param {Function} props.setOriginalAssociatedSTRsData - sets that state; closing sets `dialog` false
 * @param {Object} props.errorMessagesMainRow - the AGMs table's errors, keyed by row index
 * @param {Function} props.setErrorMessagesMainRow - sets the AGMs table's errors
 */
export const AssociatedSTRsEditDialog = ({
	originalAssociatedSTRsData,
	setOriginalAssociatedSTRsData,
	errorMessagesMainRow,
	setErrorMessagesMainRow,
}) => {
	const { originalAssociatedSTRs, isInEdit, dialog, rowIndex, mainRowProps } = originalAssociatedSTRsData;
	const [localAssociations, setLocalAssociations] = useState([]);
	const [editingRows, setEditingRows] = useState({});
	const [errorMessages, setErrorMessages] = useState({});
	const [isValidating, setIsValidating] = useState(false);
	const validationService = new ValidationService();
	const toast_topright = useRef(null);

	const relationTerms = useVocabularyTermSetService('agm_str_relation');
	const columnEditors = editors(relationTerms);

	const strategy = useLocalRowsStrategy({
		rows: localAssociations,
		setRows: setLocalAssociations,
		errors: errorMessages,
	});

	const showDialogHandler = () => {
		const associations = structuredClone(originalAssociatedSTRs || []);
		associations.forEach((row) => addDataKey(row));
		setLocalAssociations(associations);
		setEditingRows(Object.fromEntries(associations.map((row) => [row.dataKey, true])));
		setErrorMessages({});
	};

	const hideDialog = () => {
		setErrorMessages({});
		setOriginalAssociatedSTRsData((originalAssociatedSTRsData) => ({
			...originalAssociatedSTRsData,
			dialog: false,
		}));
		setLocalAssociations([]);
	};

	const createNewAssociationHandler = () => {
		const newRow = { relation: null, [OBJECT_FIELD]: null, internal: false, obsolete: false };
		addDataKey(newRow);
		setEditingRows((previous) => ({ ...previous, [newRow.dataKey]: true }));
		setLocalAssociations((previous) => [newRow, ...previous]);
	};

	const handleDeleteAssociation = (event, dataKey) => {
		setLocalAssociations((previous) => previous.filter((row) => row.dataKey !== dataKey));
		setEditingRows((previous) => {
			const updated = { ...previous };
			delete updated[dataKey];
			return updated;
		});
	};

	const saveDataHandler = () => {
		const associations = structuredClone(localAssociations);
		associations.forEach((row) => delete row.dataKey);
		mainRowProps?.editorCallback?.(associations);

		setErrorMessagesMainRow(markPendingEdits(errorMessagesMainRow, rowIndex, FIELD));

		setOriginalAssociatedSTRsData((originalAssociatedSTRsData) => ({
			...originalAssociatedSTRsData,
			dialog: false,
		}));
	};

	const findRowErrors = async () => {
		const rowErrors = {};
		const validRows = [];
		for (const row of localAssociations) {
			const { dataKey, ...association } = row;
			if (association[OBJECT_FIELD] && !association[OBJECT_FIELD].id) {
				rowErrors[dataKey] = { [OBJECT_FIELD]: { severity: 'error', message: 'Select from the autosuggest' } };
				continue;
			}
			const result = await validationService.validate(
				Endpoints.Entity.AGM_STR_ASSOCIATION,
				withoutAuditFields(association)
			);
			if (result.isError) {
				const fieldErrors =
					result.data && Object.keys(result.data).length > 0 ? result.data : { [OBJECT_FIELD]: INVALID_MESSAGE };
				rowErrors[dataKey] = {};
				Object.keys(fieldErrors).forEach((field) => {
					rowErrors[dataKey][field] = { severity: 'error', message: fieldErrors[field] };
				});
				continue;
			}
			validRows.push(row);
		}
		flagDuplicates(validRows, rowErrors);
		return rowErrors;
	};

	const validateAndSave = async () => {
		setIsValidating(true);
		try {
			const rowErrors = await findRowErrors();
			if (Object.keys(rowErrors).length > 0) {
				setErrorMessages(rowErrors);
				toast_topright.current.show([
					{
						life: 7000,
						severity: 'error',
						summary: 'Validation error',
						detail: 'Please fix validation errors before saving',
						sticky: false,
					},
				]);
			} else {
				saveDataHandler();
			}
		} finally {
			setIsValidating(false);
		}
	};

	const footerTemplate = () => (
		<div>
			<Button label="Cancel" icon="pi pi-times" onClick={hideDialog} className="p-button-text" />
			<Button label="Add STR" icon="pi pi-plus" onClick={createNewAssociationHandler} />
			<Button
				label="Keep Edits"
				icon={isValidating ? 'pi pi-spin pi-spinner' : 'pi pi-check'}
				onClick={validateAndSave}
				disabled={isValidating}
			/>
		</div>
	);

	return (
		<div>
			<Toast ref={toast_topright} position="top-right" />
			<Dialog
				visible={!!dialog && !!isInEdit}
				className="w-10"
				modal
				onHide={hideDialog}
				closable={false}
				onShow={showDialogHandler}
				footer={footerTemplate}
			>
				<h3>Associated STRs</h3>
				<TableEditorProvider strategy={strategy}>
					<DataTable
						value={localAssociations}
						dataKey="dataKey"
						showGridlines
						editMode="row"
						editingRows={editingRows}
						onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
						cellMemo={false}
					>
						<Column
							editor={(editorOptions) => (
								<DeleteAction deletionHandler={handleDeleteAssociation} id={editorOptions?.rowData?.dataKey} />
							)}
							header="Actions"
							className="max-w-4rem"
							bodyClassName="text-center"
							headerClassName="surface-0"
							frozen
						/>
						{STR_ASSOCIATION_COLUMNS.map(({ field, header, body }) => (
							<Column
								key={field}
								field={field}
								header={header}
								headerClassName="surface-0"
								body={body}
								editor={columnEditors[field] ?? ((editorOptions) => body(editorOptions.rowData))}
							/>
						))}
					</DataTable>
				</TableEditorProvider>
			</Dialog>
		</div>
	);
};
