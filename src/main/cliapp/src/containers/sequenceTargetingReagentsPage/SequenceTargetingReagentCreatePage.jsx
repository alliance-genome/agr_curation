import { useEffect, useMemo, useRef, useState } from 'react';
import { Toast } from 'primereact/toast';
import { Splitter, SplitterPanel } from 'primereact/splitter';
import { Button } from 'primereact/button';
import { useNavigate } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { SequenceTargetingReagentService } from '../../service/SequenceTargetingReagentService';
import ErrorBoundary from '../../components/Error/ErrorBoundary';
import { StickyHeader } from '../../components/StickyHeader';
import { StickyFooter } from '../../components/StickyFooter';
import { LoadingOverlay } from '../../components/LoadingOverlay';
import { SaveProgressOverlay } from '../../components/SaveProgressOverlay';
import { SubResourcesProvider } from '../../components/SubResourcesContext';
import { FormFieldVisibilityMenu, useFormFieldVisibility } from '../../components/FormFieldVisibility';
import { useSaveProgress } from '../../hooks/useSaveProgress';
import { processErrors } from '../../utils/processErrors';
import { capitalize, encodeIdentifier, errorMessageOf, getDetailIdentifier, getIdentifier } from '../../utils/utils';
import { useSequenceTargetingReagentReducer } from './useSequenceTargetingReagentReducer';
import { useSequenceTargetingReagentSubResources } from './useSequenceTargetingReagentSubResources';
import { useCopyStrSource } from './useCopyStrSource';
import { buildNewStr, buildStrCopy, buildStrDetailPayload } from './utils';
import { SequenceTargetingReagentForm, STR_CREATE_TOGGLEABLE_FIELDS } from './SequenceTargetingReagentForm';

const STR_STEP = 'sequenceTargetingReagent';
const STR_TABLE_PATH = '/sequenceTargetingReagents';

// What messages call a saved STR: its identifier, or its name when it has none.
const labelOf = (str) => getIdentifier(str) || str.name;

/**
 * The page that creates an STR, opened in a new tab from the STR table and the STR detail page. Its fields are edited
 * as on the detail page. A `from` search parameter names an STR to start from, whose fields and lists are copied.
 *
 * Saving creates the STR with its name, STR type, taxon and internal, which mints its AGRKB curie. Each list the
 * curator filled in is then written through the list's own sub-resource, as the detail page does. A list that fails
 * leaves the STR created: the page stays, and saving again updates that STR and writes only the lists not yet saved.
 *
 * @returns {JSX.Element}
 */
export default function SequenceTargetingReagentCreatePage() {
	const navigate = useNavigate();
	const strService = useMemo(() => new SequenceTargetingReagentService(), []);
	const toastSuccess = useRef(null);
	const toastError = useRef(null);
	const { strState, strDispatch } = useSequenceTargetingReagentReducer();
	const fieldVisibility = useFormFieldVisibility('SequenceTargetingReagentCreate', STR_CREATE_TOGGLEABLE_FIELDS);
	const { visibleFields, setVisibleFields, showAllFields, isVisible } = fieldVisibility;
	const {
		subResources,
		saveDirty: saveDirtySubResources,
		dirtySteps: dirtySubResourceSteps,
		resetAll: resetSubResources,
		carryOverAll: carryOverSubResources,
	} = useSequenceTargetingReagentSubResources();
	const saveProgress = useSaveProgress();
	// Set once Save & Close has saved everything, while the page shows that before moving on to the STR.
	const [isLeaving, setIsLeaving] = useState(false);
	// Held so that saving again after a list failed updates the STR that already exists, rather than creating
	// a second one.
	const createdStr = useRef(null);

	useEffect(() => {
		strDispatch({ type: 'SET', value: buildNewStr() });
	}, [strDispatch]);

	const { isLoading: copySourceIsLoading } = useCopyStrSource({
		strDispatch,
		subResources,
		fieldVisibility,
		toastError,
	});

	const { mutateAsync: createStr } = useMutation({
		mutationFn: (str) => strService.createSequenceTargetingReagent(str),
	});

	// Saving again once the STR exists updates it through updateDetail, which leaves the lists to their own
	// sub-resources.
	const { mutateAsync: updateStr } = useMutation({
		mutationFn: (str) => strService.saveSequenceTargetingReagentDetail(str),
	});

	const showErrors = (errors) =>
		toastError.current.show(errors.map((error) => ({ life: 10000, severity: 'error', sticky: false, ...error })));

	const showSaveError = (error) => {
		showErrors([{ summary: 'STR not saved: ', detail: errorMessageOf(error) }]);

		try {
			processErrors(error?.response?.data, strDispatch, strState.sequenceTargetingReagent);
		} catch (processingError) {
			console.error(processingError);
		}
	};

	// The form keeps the saved STR's values and rows, so the next STR can be entered as a small change to this one.
	// Rows that cannot be copied are cleared, since the saved STR's own rows would not be saved with the next one.
	const startNextStr = async (str) => {
		strDispatch({ type: 'SET', value: buildStrCopy(str, isVisible) });
		try {
			await carryOverSubResources(isVisible);
		} catch (error) {
			resetSubResources();
			showErrors([{ summary: 'Lists not copied to the next STR: ', detail: errorMessageOf(error) }]);
		}
	};

	// Saves the STR and then its lists. Resolves to the saved STR, or to null when any of it was not saved.
	const saveStr = async () => {
		const isRetry = !!createdStr.current;
		let str;
		try {
			const payload = buildStrDetailPayload(strState.sequenceTargetingReagent);
			const result = isRetry ? await updateStr(payload) : await createStr(payload);
			str = result?.data?.entity;
			if (!str) throw new Error('The server did not return the STR. Check the STR table before saving again.');
		} catch (error) {
			saveProgress.settle(STR_STEP, { isSuccess: false });
			showSaveError(error);
			return null;
		}

		createdStr.current = str;
		saveProgress.settle(STR_STEP, { isSuccess: true });
		if (!isRetry) {
			toastSuccess.current.show({
				severity: 'success',
				summary: 'Successful',
				detail: `STR ${labelOf(str)} created`,
			});
		}

		const subResourceOutcomes = await saveDirtySubResources(str.id, {
			onStart: saveProgress.start,
			onSettle: saveProgress.settle,
		});
		const failedSubResources = subResourceOutcomes.filter(({ outcome }) => !outcome.isSuccess);
		if (failedSubResources.length === 0) {
			createdStr.current = null;
			return str;
		}

		// The form takes on the saved STR, whose id saving again needs.
		strDispatch({ type: 'SET', value: str });
		showErrors(
			failedSubResources.map(({ label, outcome }) => ({
				summary: `${capitalize(label)} not saved: `,
				detail: `${outcome.message}. STR ${labelOf(str)} was created - fix the rows and save again, or finish them on its detail page.`,
			}))
		);
		return null;
	};

	const handleSubmit = async (event, closeAfterSubmit) => {
		event.preventDefault();
		strDispatch({ type: 'SUBMIT' });
		saveProgress.begin([{ key: STR_STEP, label: 'STR' }, ...dirtySubResourceSteps]);
		saveProgress.start(STR_STEP);

		let nextPath = null;
		let overlayClosed;
		try {
			const str = await saveStr();
			if (str && closeAfterSubmit) {
				// The curator sees everything saved before the page moves on; saving again meanwhile is not offered.
				setIsLeaving(true);
				// Without a curie, which the API leaves unset when the identifier service is down, there is no page to open.
				const identifier = getDetailIdentifier(str);
				nextPath = identifier ? `/sequencetargetingreagent/${encodeIdentifier(identifier)}` : STR_TABLE_PATH;
			} else if (str) {
				await startNextStr(str);
			}
		} catch (error) {
			// Saving again updates the STR if it was created, so the form takes on its id.
			if (createdStr.current) strDispatch({ type: 'SET', value: createdStr.current });
			showErrors([{ summary: 'Page error: ', detail: errorMessageOf(error) }]);
		} finally {
			// Whatever happened, the overlay closes, with anything not written shown as not saved.
			saveProgress.skipRemaining();
			overlayClosed = saveProgress.finish();
		}

		if ((await overlayClosed) && nextPath) navigate(nextPath);
	};

	const handleClear = (event) => {
		event.preventDefault();
		strDispatch({ type: 'SET', value: buildNewStr() });
		resetSubResources();
		createdStr.current = null;
	};

	const handleCancel = (event) => {
		event.preventDefault();
		navigate(STR_TABLE_PATH);
	};

	const isSaveDisabled = saveProgress.isSaving || isLeaving;

	return (
		<>
			<Toast ref={toastError} position="top-left" />
			<Toast ref={toastSuccess} position="top-right" />
			<SaveProgressOverlay isOpen={saveProgress.isOpen} steps={saveProgress.steps} />
			<LoadingOverlay isLoading={copySourceIsLoading} message="Loading STR to clone..." />
			<ErrorBoundary>
				<StickyHeader>
					<Splitter className="bg-primary-reverse border-none lg:h-5rem" gutterSize={0}>
						<SplitterPanel size={45} className="flex justify-content-start ml-5 py-3 ">
							<h1>Add STR</h1>
						</SplitterPanel>
						<SplitterPanel size={55} className="flex align-items-center justify-content-end gap-2 pr-5 py-3">
							<FormFieldVisibilityMenu
								toggleableFields={STR_CREATE_TOGGLEABLE_FIELDS}
								visibleFields={visibleFields}
								setVisibleFields={setVisibleFields}
								showAllFields={showAllFields}
							/>
						</SplitterPanel>
					</Splitter>
				</StickyHeader>
				<div className="pb-8">
					<SubResourcesProvider value={subResources}>
						<SequenceTargetingReagentForm state={strState} dispatch={strDispatch} isVisible={isVisible} mode="create" />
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
