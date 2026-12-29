import { useMemo, useRef } from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { SubResourcesProvider } from '../../components/SubResourcesContext';
import { useEntitySubResource } from '../../hooks/useEntitySubResource';
import { SequenceTargetingReagentSubResourceService } from '../../service/SequenceTargetingReagentSubResourceService';
import { STR_SUB_RESOURCES } from './constants';
import { TargetedGenesForm } from './targetedGenes/TargetedGenesForm';

const TITLE = 'Targeted Genes';

// The open pop-up. It is mounted only while open, so each opening reads the STR's targeted genes afresh.
const TargetedGenesEditor = ({ sequenceTargetingReagentId, onSaved, hideDialog, toast }) => {
	const subResourceService = useMemo(() => new SequenceTargetingReagentSubResourceService(), []);
	const targetedGenes = useEntitySubResource(
		STR_SUB_RESOURCES.sequenceTargetingReagentGeneAssociations,
		subResourceService,
		sequenceTargetingReagentId
	);
	const { rows, save, isLoading, isSaving, loadError } = targetedGenes;

	const handleSave = async () => {
		const outcome = await save();
		if (!outcome.isSuccess) {
			toast.current?.show({
				life: 7000,
				severity: 'error',
				summary: `${TITLE} not saved: `,
				detail: outcome.message,
				sticky: false,
			});
			return;
		}
		onSaved(sequenceTargetingReagentId, rows);
		toast.current?.show({ severity: 'success', summary: 'Saved', detail: `${TITLE} saved` });
		hideDialog();
	};

	const footer = (
		<div>
			<Button label="Cancel" icon="pi pi-times" onClick={hideDialog} className="p-button-text" disabled={isSaving} />
			<Button
				label="Save"
				icon={isSaving ? 'pi pi-spin pi-spinner' : 'pi pi-check'}
				onClick={handleSave}
				// Saving replaces the stored list, so it waits for the read
				disabled={isSaving || isLoading || Boolean(loadError)}
			/>
		</div>
	);

	return (
		<Dialog visible className="w-11" modal onHide={hideDialog} closable={!isSaving} footer={footer}>
			<SubResourcesProvider value={{ sequenceTargetingReagentGeneAssociations: targetedGenes }}>
				{/* The create mode leaves out the section's own Save button, as the pop-up has one */}
				<TargetedGenesForm mode="create" />
			</SubResourcesProvider>
		</Dialog>
	);
};

/**
 * An editable pop-up for an STR's targeted genes, opened from their column while the STR's row is being edited. They
 * are read and saved through their own endpoint, not with the row: Save replaces the stored list at once.
 *
 * @param {Object} props
 * @param {Object} props.data - `{dialog, sequenceTargetingReagentId}`: whether it is open, and the STR
 * @param {Function} props.setData - the data's setter
 * @param {(sequenceTargetingReagentId: number, associations: Object[]) => void} props.onSaved - called with the STR
 *   and its saved gene associations
 * @returns {JSX.Element}
 */
export const TargetedGenesEditDialog = ({ data, setData, onSaved }) => {
	const { dialog, sequenceTargetingReagentId } = data;
	const toast = useRef(null);

	const hideDialog = () => setData((previous) => ({ ...previous, dialog: false }));

	return (
		<>
			<Toast ref={toast} position="top-right" />
			{dialog && (
				<TargetedGenesEditor
					sequenceTargetingReagentId={sequenceTargetingReagentId}
					onSaved={onSaved}
					hideDialog={hideDialog}
					toast={toast}
				/>
			)}
		</>
	);
};
