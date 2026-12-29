import { useRef, useState } from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { NewButton } from '../../components/Actions/NewButton';
import { TableEditorProvider } from '../../components/Editors/fields/TableEditorContext';
import { useLocalRowsStrategy } from '../../components/Editors/fields/strategies/useLocalRowsStrategy';
import { useSubResourceRows } from '../../hooks/useSubResourceRows';
import { addDataKey, KEEP_ROWS_IN_EDIT_MODE } from '../../utils/rows';
import { markPendingEdits } from '../../utils/pendingEdits';
import { plainStringList } from '../../utils/plainStringLists';
import { PlainSynonymsFormTable } from '../../components/synonyms/PlainSynonymsFormTable';

const SYNONYM_ROWS = plainStringList({
	path: 'synonyms',
	label: 'synonyms',
	errorField: 'synonyms',
	rowField: 'synonym',
});

// The API refuses a blank synonym and a repeated one, with these messages.
const findErrors = (rows) => {
	const errors = {};
	const seen = new Set();
	rows.forEach(({ dataKey, synonym }) => {
		const text = synonym?.trim();
		if (!text || seen.has(text)) {
			const message = text ? 'Duplicate entries found' : 'Required field is empty';
			errors[dataKey] = { synonym: { severity: 'error', message } };
		}
		seen.add(text);
	});
	return errors;
};

// The open pop-up. It is mounted only while open, so each opening starts from the row's synonyms.
const SynonymsEditor = ({ synonyms, onKeep, onCancel }) => {
	const tableRef = useRef(null);
	const [rows, setRows] = useState(() => SYNONYM_ROWS.prepare(synonyms));
	const [errorMessages, setErrorMessages] = useState({});
	const { editingRows, addRow, deletionHandler } = useSubResourceRows({ rows, setRows, setErrorMessages });
	const strategy = useLocalRowsStrategy({ rows, setRows, errors: errorMessages });

	const handleNewSynonym = () => {
		const newRow = { synonym: '' };
		addDataKey(newRow);
		addRow(newRow);
	};

	const handleKeepEdits = () => {
		const errors = findErrors(rows);
		setErrorMessages(errors);
		if (Object.keys(errors).length === 0) {
			onKeep(rows.map((row) => SYNONYM_ROWS.strip(row).trim()));
		}
	};

	const footer = (
		<div>
			<Button label="Cancel" icon="pi pi-times" onClick={onCancel} className="p-button-text" />
			<NewButton label="New Synonym" onClick={handleNewSynonym} />
			<Button label="Keep Edits" icon="pi pi-check" onClick={handleKeepEdits} />
		</div>
	);

	return (
		<Dialog visible className="w-6" modal onHide={onCancel} closable={false} footer={footer}>
			<h3>Synonyms</h3>
			<TableEditorProvider strategy={strategy}>
				<PlainSynonymsFormTable
					synonyms={rows}
					editingRows={editingRows}
					onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
					tableRef={tableRef}
					deletionHandler={deletionHandler}
				/>
			</TableEditorProvider>
		</Dialog>
	);
};

/**
 * A pop-up for editing a table row's synonyms where they are held as plain strings, one per line, so that a synonym
 * can contain a comma. Keep Edits hands the list back through the row's editor callback and marks the row as having
 * pending edits; the row's own save writes it.
 *
 * @param {Object} props
 * @param {Object} props.originalSynonymsData - `{originalSynonyms, dialog, rowIndex, mainRowProps}`: the row's
 *   synonyms, whether the pop-up is open, the row's index and its PrimeReact editor options
 * @param {Function} props.setOriginalSynonymsData - its setter
 * @param {Object} props.errorMessagesMainRow - the table's errors, keyed by row index
 * @param {Function} props.setErrorMessagesMainRow - its setter
 * @returns {JSX.Element|null}
 */
export const PlainSynonymsEditDialog = ({
	originalSynonymsData,
	setOriginalSynonymsData,
	errorMessagesMainRow,
	setErrorMessagesMainRow,
}) => {
	const { originalSynonyms, dialog, rowIndex, mainRowProps } = originalSynonymsData;

	if (!dialog) return null;

	const hideDialog = () => setOriginalSynonymsData((previous) => ({ ...previous, dialog: false }));

	const handleKeep = (synonyms) => {
		mainRowProps.editorCallback(synonyms);
		setErrorMessagesMainRow(markPendingEdits(errorMessagesMainRow, rowIndex, 'synonyms'));
		hideDialog();
	};

	return <SynonymsEditor synonyms={originalSynonyms} onKeep={handleKeep} onCancel={hideDialog} />;
};
