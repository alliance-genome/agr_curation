import { Dialog } from 'primereact/dialog';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { STR_ASSOCIATION_COLUMNS } from './strAssociationColumns';

/**
 * Read-only pop-up listing an AGM's STR associations, one row per association with every field of
 * `STR_ASSOCIATION_COLUMNS`. It stays closed when opened from the row editor.
 *
 * @param {Object} props
 * @param {Object} props.originalAssociatedSTRsData - `originalAssociatedSTRs` (the associations), `dialog` (open) and
 *   `isInEdit` (opened from the row editor)
 * @param {Function} props.setOriginalAssociatedSTRsData - sets that state; closing sets `dialog` false
 */
export const AssociatedSTRsReadOnlyDialog = ({ originalAssociatedSTRsData, setOriginalAssociatedSTRsData }) => {
	const { originalAssociatedSTRs, dialog, isInEdit } = originalAssociatedSTRsData;

	const hideDialog = () => {
		setOriginalAssociatedSTRsData((originalAssociatedSTRsData) => ({
			...originalAssociatedSTRsData,
			dialog: false,
		}));
	};

	return (
		<Dialog visible={!!dialog && !isInEdit} className="w-8" modal onHide={hideDialog} closable>
			<h3>Associated STRs</h3>
			<DataTable value={originalAssociatedSTRs || []} dataKey="id" showGridlines>
				{STR_ASSOCIATION_COLUMNS.map(({ field, header, body }) => (
					<Column key={field} field={field} header={header} body={body} />
				))}
			</DataTable>
		</Dialog>
	);
};
