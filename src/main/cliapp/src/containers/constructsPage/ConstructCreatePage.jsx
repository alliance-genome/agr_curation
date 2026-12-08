import { useEffect, useMemo, useRef, useState } from 'react';
import { Toast } from 'primereact/toast';
import { Splitter, SplitterPanel } from 'primereact/splitter';
import { Button } from 'primereact/button';
import { useNavigate } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { ConstructService } from '../../service/ConstructService';
import ErrorBoundary from '../../components/Error/ErrorBoundary';
import { StickyHeader } from '../../components/StickyHeader';
import { StickyFooter } from '../../components/StickyFooter';
import { SaveProgressOverlay } from '../../components/SaveProgressOverlay';
import { SubResourcesProvider } from '../../components/SubResourcesContext';
import { FormFieldVisibilityMenu, useFormFieldVisibility } from '../../components/FormFieldVisibility';
import { useSaveProgress } from '../../hooks/useSaveProgress';
import { processErrors } from '../../utils/processErrors';
import { capitalize, encodeIdentifier, errorMessageOf, getDetailIdentifier, getIdentifier } from '../../utils/utils';
import { useConstructReducer } from './useConstructReducer';
import { useConstructSubResources } from './useConstructSubResources';
import { buildConstructCopy, buildConstructCreatePayload, buildNewConstruct } from './utils';
import { ConstructForm, CONSTRUCT_CREATE_TOGGLEABLE_FIELDS } from './ConstructForm';

const CONSTRUCT_STEP = 'construct';

/**
 * The page that creates a construct (SCRUM-6387), opened in a new tab from the Constructs table and the Construct
 * detail page. Its fields are edited as on the detail page.
 *
 * Saving creates the construct with its symbol, name and flags, which mints its AGRKB curie. Each list the curator
 * filled in is then written through the list's own sub-resource, as the detail page does. A list that fails leaves
 * the construct created: the page stays, and saving again updates that construct and writes only the lists not yet
 * saved.
 */
export default function ConstructCreatePage() {
	const navigate = useNavigate();
	const constructService = useMemo(() => new ConstructService(), []);
	const toastSuccess = useRef(null);
	const toastError = useRef(null);
	const { constructState, constructDispatch } = useConstructReducer();
	const { visibleFields, setVisibleFields, showAllFields, isVisible } = useFormFieldVisibility(
		'ConstructCreate',
		CONSTRUCT_CREATE_TOGGLEABLE_FIELDS
	);
	const {
		subResources,
		saveDirty: saveDirtySubResources,
		dirtySteps: dirtySubResourceSteps,
		resetAll: resetSubResources,
		carryOverAll: carryOverSubResources,
	} = useConstructSubResources();
	const saveProgress = useSaveProgress();
	// Set once Save & Close has saved everything, while the page shows that before moving on to the construct.
	const [isLeaving, setIsLeaving] = useState(false);
	// Held so that saving again after a list failed updates the construct that already exists, rather than creating
	// a second one.
	const createdConstruct = useRef(null);

	useEffect(() => {
		constructDispatch({ type: 'SET', value: buildNewConstruct() });
	}, [constructDispatch]);

	const { mutateAsync: createConstruct } = useMutation({
		mutationFn: (construct) => constructService.createConstruct(construct),
	});

	// Saving again once the construct exists updates it through updateDetail, which leaves the lists to their own
	// sub-resources.
	const { mutateAsync: updateConstruct } = useMutation({
		mutationFn: (construct) => constructService.saveConstructDetail(construct),
	});

	const showSaveError = (error) => {
		const data = error?.response?.data;
		const messages = [{ summary: 'Construct not saved: ', detail: errorMessageOf(error) }];
		// The form has no Unique ID field to show this against: it is built from the symbol, the name and the components
		if (data?.errorMessages?.uniqueId) {
			messages.push({
				summary: 'Unique ID: ',
				detail: 'A construct with this symbol and name already exists',
			});
		}
		toastError.current.show(messages.map((message) => ({ life: 10000, severity: 'error', sticky: false, ...message })));

		try {
			processErrors(data, constructDispatch, constructState.construct);
		} catch (processingError) {
			console.error(processingError);
		}
	};

	const handleSubmit = async (event, closeAfterSubmit) => {
		event.preventDefault();
		constructDispatch({ type: 'SUBMIT' });
		saveProgress.begin([{ key: CONSTRUCT_STEP, label: 'Construct' }, ...dirtySubResourceSteps]);
		saveProgress.start(CONSTRUCT_STEP);

		const isRetry = !!createdConstruct.current;
		let construct;
		try {
			const result = isRetry
				? await updateConstruct(constructState.construct)
				: await createConstruct(buildConstructCreatePayload(constructState.construct));
			construct = result?.data?.entity;
		} catch (error) {
			saveProgress.settle(CONSTRUCT_STEP, { isSuccess: false });
			saveProgress.skipRemaining();
			saveProgress.finish();
			showSaveError(error);
			return;
		}

		createdConstruct.current = construct;
		saveProgress.settle(CONSTRUCT_STEP, { isSuccess: true });
		if (!isRetry) {
			toastSuccess.current.show({
				severity: 'success',
				summary: 'Successful',
				detail: `Construct ${getIdentifier(construct)} created`,
			});
		}

		let subResourceOutcomes;
		try {
			subResourceOutcomes = await saveDirtySubResources(construct.id, {
				onStart: saveProgress.start,
				onSettle: saveProgress.settle,
			});
		} catch (error) {
			constructDispatch({ type: 'SET', value: construct });
			saveProgress.skipRemaining();
			saveProgress.finish();
			toastError.current.show([
				{ life: 10000, severity: 'error', summary: 'Page error: ', detail: errorMessageOf(error), sticky: false },
			]);
			return;
		}
		const failedSubResources = subResourceOutcomes.filter(({ outcome }) => !outcome.isSuccess);

		if (failedSubResources.length > 0) {
			// The form takes on the saved construct, so its single-object sections carry the ids that saving again needs
			constructDispatch({ type: 'SET', value: construct });
			saveProgress.finish();
			toastError.current.show(
				failedSubResources.map(({ label, outcome }) => ({
					life: 10000,
					severity: 'error',
					summary: `${capitalize(label)} not saved: `,
					detail: `${outcome.message}. Construct ${getIdentifier(construct)} was created - fix the rows and save again, or finish them on its detail page.`,
					sticky: false,
				}))
			);
			return;
		}

		createdConstruct.current = null;
		if (closeAfterSubmit) {
			// The curator sees everything saved before the page moves on; saving again meanwhile is not offered.
			setIsLeaving(true);
			if (await saveProgress.finish()) navigate(`/construct/${encodeIdentifier(getDetailIdentifier(construct))}`);
		} else {
			// The form keeps the saved construct's values and rows, so the next construct can be entered as a small
			// change to this one.
			constructDispatch({ type: 'SET', value: buildConstructCopy(construct, isVisible) });
			carryOverSubResources(isVisible);
			saveProgress.finish();
		}
	};

	const handleClear = (event) => {
		event.preventDefault();
		constructDispatch({ type: 'SET', value: buildNewConstruct() });
		resetSubResources();
		createdConstruct.current = null;
	};

	const handleCancel = (event) => {
		event.preventDefault();
		navigate('/constructs');
	};

	const isSaveDisabled = saveProgress.isSaving || isLeaving;

	return (
		<>
			<Toast ref={toastError} position="top-left" />
			<Toast ref={toastSuccess} position="top-right" />
			<SaveProgressOverlay isOpen={saveProgress.isOpen} steps={saveProgress.steps} />
			<ErrorBoundary>
				<StickyHeader>
					<Splitter className="bg-primary-reverse border-none lg:h-5rem" gutterSize={0}>
						<SplitterPanel size={45} className="flex justify-content-start ml-5 py-3 ">
							<h1>Add Construct</h1>
						</SplitterPanel>
						<SplitterPanel size={55} className="flex align-items-center justify-content-end gap-2 pr-5 py-3">
							<FormFieldVisibilityMenu
								toggleableFields={CONSTRUCT_CREATE_TOGGLEABLE_FIELDS}
								visibleFields={visibleFields}
								setVisibleFields={setVisibleFields}
								showAllFields={showAllFields}
							/>
						</SplitterPanel>
					</Splitter>
				</StickyHeader>
				<div className="pb-8">
					<SubResourcesProvider value={subResources}>
						<ConstructForm state={constructState} dispatch={constructDispatch} isVisible={isVisible} mode="create" />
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
