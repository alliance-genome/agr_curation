import { useMemo, useRef, useState } from 'react';
import { Toast } from 'primereact/toast';
import { Splitter, SplitterPanel } from 'primereact/splitter';
import { Button } from 'primereact/button';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import ErrorBoundary from '../../components/Error/ErrorBoundary';
import { AffectedGenomicModelService } from '../../service/AffectedGenomicModelService';
import { useAGMReducer } from './useAGMReducer';
import { StickyHeader } from '../../components/StickyHeader';
import { StickyFooter } from '../../components/StickyFooter';
import { LoadingOverlay } from '../../components/LoadingOverlay';
import { SaveProgressOverlay } from '../../components/SaveProgressOverlay';
import { SubResourcesProvider } from '../../components/SubResourcesContext';
import { useSaveProgress } from '../../hooks/useSaveProgress';
import { processErrors } from '../../utils/processErrors';
import { buildAgmCopy } from './utils';
import { capitalize, encodeIdentifier, errorMessageOf, getDetailIdentifier, getIdentifier } from '../../utils/utils';
import { FormFieldVisibilityMenu, useFormFieldVisibility } from '../../components/FormFieldVisibility';
import { AGMForm, AGM_CREATE_TOGGLEABLE_FIELDS } from './AGMForm';
import { useCopyAgmSource } from './useCopyAgmSource';
import { useAgmSubResources } from './useAgmSubResources';

const AGM_STEP = 'agm';

/**
 * The page that creates an AGM. Saving creates the AGM with its name and fields, which mints its AGRKB curie; each
 * list the curator filled in is then written through the list's own sub-resource, as the detail page does. A list
 * that fails leaves the AGM created: the page stays, and saving again updates that AGM and writes only the lists not
 * yet saved.
 */
export default function AffectedGenomicModelCreatePage() {
	const navigate = useNavigate();
	const { agmState, agmDispatch } = useAGMReducer();
	const { visibleFields, setVisibleFields, showAllFields, isVisible } = useFormFieldVisibility(
		'AGMCreate',
		AGM_CREATE_TOGGLEABLE_FIELDS
	);
	const agmService = useMemo(() => new AffectedGenomicModelService(), []);
	const queryClient = useQueryClient();
	const toastSuccess = useRef(null);
	const toastError = useRef(null);
	const {
		subResources,
		saveDirty: saveDirtySubResources,
		dirtySteps: dirtySubResourceSteps,
		resetAll: resetSubResources,
		carryOverAll: carryOverSubResources,
	} = useAgmSubResources();
	const { isLoading: copySourceIsLoading } = useCopyAgmSource({ agmDispatch, subResources, isVisible, toastError });
	const saveProgress = useSaveProgress();
	// Set once Save & Close has saved everything, while the page shows that before moving on to the AGM.
	const [isLeaving, setIsLeaving] = useState(false);
	// Held so that saving again after a list failed updates the AGM that already exists, rather than creating a
	// second one.
	const createdAgm = useRef(null);

	const { mutateAsync: createAgm } = useMutation({
		mutationFn: (agm) => agmService.createAGM(agm),
	});

	// Saving again once the AGM exists updates it through updateDetail, which leaves the lists to their own
	// sub-resources.
	const { mutateAsync: updateAgm } = useMutation({
		mutationFn: (agm) => agmService.saveAGMDetail(agm),
	});

	const showSaveError = (error) => {
		toastError.current.show([
			{ life: 10000, severity: 'error', summary: 'AGM not saved: ', detail: errorMessageOf(error), sticky: false },
		]);

		try {
			processErrors(error?.response?.data, agmDispatch, agmState.agm);
		} catch (processingError) {
			console.error(processingError);
		}
	};

	/**
	 * The AGM as POST /agm takes it, with the `type` its polymorphic deserialization reads to build a new AGM.
	 *
	 * @returns {Object} a copy of the form's AGM to send
	 */
	const buildCreatePayload = () => {
		const payload = { ...agmState.agm, type: 'AffectedGenomicModel' };
		// The reducer's initial taxon is {curie: ''}, which the API's required check would not catch, so an untouched
		// Taxon is sent as none.
		if (!payload.taxon?.curie) {
			delete payload.taxon;
		}
		return payload;
	};

	const handleSubmit = async (event, closeAfterSubmit) => {
		event.preventDefault();
		agmDispatch({ type: 'SUBMIT' });
		saveProgress.begin([{ key: AGM_STEP, label: 'AGM' }, ...dirtySubResourceSteps]);
		saveProgress.start(AGM_STEP);

		const isRetry = !!createdAgm.current;
		let agm;
		try {
			const result = isRetry ? await updateAgm(agmState.agm) : await createAgm(buildCreatePayload());
			agm = result?.data?.entity;
		} catch (error) {
			saveProgress.settle(AGM_STEP, { isSuccess: false });
			saveProgress.skipRemaining();
			saveProgress.finish();
			showSaveError(error);
			return;
		}

		createdAgm.current = agm;
		saveProgress.settle(AGM_STEP, { isSuccess: true });
		if (!isRetry) {
			// The table's search query is keyed on 'AffectedGenomicModels', so this brings the new row into view.
			queryClient.invalidateQueries({ queryKey: ['AffectedGenomicModels'] });
			toastSuccess.current.show({
				severity: 'success',
				summary: 'Successful',
				detail: `AGM ${getIdentifier(agm)} created`,
			});
		}

		let subResourceOutcomes;
		try {
			subResourceOutcomes = await saveDirtySubResources(agm.id, {
				onStart: saveProgress.start,
				onSettle: saveProgress.settle,
			});
		} catch (error) {
			agmDispatch({ type: 'SET', value: agm });
			saveProgress.skipRemaining();
			saveProgress.finish();
			toastError.current.show([
				{ life: 10000, severity: 'error', summary: 'Page error: ', detail: errorMessageOf(error), sticky: false },
			]);
			return;
		}
		const failedSubResources = subResourceOutcomes.filter(({ outcome }) => !outcome.isSuccess);

		if (failedSubResources.length > 0) {
			// The form takes on the saved AGM, so its name carries the id that saving again needs.
			agmDispatch({ type: 'SET', value: agm });
			saveProgress.finish();
			toastError.current.show(
				failedSubResources.map(({ label, outcome }) => ({
					life: 10000,
					severity: 'error',
					summary: `${capitalize(label)} not saved: `,
					detail: `${outcome.message}. AGM ${getIdentifier(agm)} was created - fix the rows and save again, or finish them on its detail page.`,
					sticky: false,
				}))
			);
			return;
		}

		createdAgm.current = null;
		if (closeAfterSubmit) {
			// The curator sees everything saved before the page moves on; saving again meanwhile is not offered.
			setIsLeaving(true);
			if (await saveProgress.finish()) navigate(`/agm/${encodeIdentifier(getDetailIdentifier(agm))}`);
		} else {
			// The form keeps the saved AGM's values and rows, copied as Clone copies them, so the next AGM can be
			// entered as a small change to this one.
			agmDispatch({ type: 'SET', value: buildAgmCopy(agm) });
			carryOverSubResources(isVisible);
			saveProgress.finish();
		}
	};

	const handleClear = (event) => {
		event.preventDefault();
		agmDispatch({ type: 'RESET' });
		resetSubResources();
		createdAgm.current = null;
	};

	const handleCancel = (event) => {
		event.preventDefault();
		navigate('/agms');
	};

	const isSaveDisabled = saveProgress.isSaving || isLeaving;

	return (
		<>
			<Toast ref={toastError} position="top-left" />
			<Toast ref={toastSuccess} position="top-right" />
			<SaveProgressOverlay isOpen={saveProgress.isOpen} steps={saveProgress.steps} />
			<LoadingOverlay isLoading={copySourceIsLoading} message="Loading AGM to clone..." />
			<ErrorBoundary>
				<StickyHeader>
					<Splitter className="bg-primary-reverse border-none lg:h-5rem" gutterSize={0}>
						<SplitterPanel size={45} className="flex justify-content-start ml-5 py-3 ">
							<h1>Add AGM</h1>
						</SplitterPanel>
						<SplitterPanel size={55} className="flex align-items-center justify-content-end gap-2 pr-5 py-3">
							<FormFieldVisibilityMenu
								toggleableFields={AGM_CREATE_TOGGLEABLE_FIELDS}
								visibleFields={visibleFields}
								setVisibleFields={setVisibleFields}
								showAllFields={showAllFields}
							/>
						</SplitterPanel>
					</Splitter>
				</StickyHeader>
				<div className="pb-8">
					<SubResourcesProvider value={subResources}>
						<AGMForm state={agmState} dispatch={agmDispatch} isVisible={isVisible} mode="create" />
					</SubResourcesProvider>
				</div>
				<StickyFooter>
					<Splitter className="bg-primary-reverse border-none" gutterSize={0}>
						<SplitterPanel size={50} className="flex justify-content-start ml-5 py-3">
							<Button label="Clear" icon="pi pi-undo" className="p-button-text" onClick={handleClear} />
							<Button label="Cancel" icon="pi pi-times" className="p-button-text" onClick={handleCancel} />
						</SplitterPanel>
						<SplitterPanel size={50} className="flex justify-content-end mr-5 py-3">
							<Button
								label="Save & Close"
								icon="pi pi-check"
								severity="success"
								onClick={(event) => handleSubmit(event, true)}
								disabled={isSaveDisabled}
							/>
							<Button
								label="Save & Add Another"
								icon="pi pi-check"
								severity="success"
								className="ml-2"
								onClick={(event) => handleSubmit(event, false)}
								disabled={isSaveDisabled}
							/>
						</SplitterPanel>
					</Splitter>
				</StickyFooter>
			</ErrorBoundary>
		</>
	);
}
