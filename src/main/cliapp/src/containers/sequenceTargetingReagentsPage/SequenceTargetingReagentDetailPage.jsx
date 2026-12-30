import { useEffect, useMemo, useRef } from 'react';
import { Toast } from 'primereact/toast';
import { Splitter, SplitterPanel } from 'primereact/splitter';
import { Button } from 'primereact/button';
import { ProgressSpinner } from 'primereact/progressspinner';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery } from '@tanstack/react-query';
import { useDetailIdentifier } from '../../hooks/useDetailIdentifier';
import { SequenceTargetingReagentService } from '../../service/SequenceTargetingReagentService';
import ErrorBoundary from '../../components/Error/ErrorBoundary';
import { StickyHeader } from '../../components/StickyHeader';
import { DeleteButton } from '../../components/Actions/DeleteButton';
import { useDeleteOrDeprecateDialogs } from '../../components/DeleteOrDeprecateDialogs';
import { DetailPageHeading } from '../../components/DetailPageHeading';
import { DetailPageNotFound } from '../../components/DetailPageNotFound';
import { LoadingOverlay } from '../../components/LoadingOverlay';
import { SaveProgressOverlay, SaveProgressProvider } from '../../components/SaveProgressOverlay';
import { SubResourcesProvider } from '../../components/SubResourcesContext';
import { FormFieldVisibilityMenu, useFormFieldVisibility } from '../../components/FormFieldVisibility';
import { useSaveProgress } from '../../hooks/useSaveProgress';
import { processErrors } from '../../utils/processErrors';
import { capitalize, errorMessageOf, getDetailIdentifier } from '../../utils/utils';
import { useSequenceTargetingReagentReducer } from './useSequenceTargetingReagentReducer';
import { useSequenceTargetingReagentSubResources } from './useSequenceTargetingReagentSubResources';
import { CopyStrButton, NewStrButton } from './NewStrButton';
import { buildStrDetailPayload, getPendingStrFields } from './utils';
import { SequenceTargetingReagentForm, STR_DETAIL_TOGGLEABLE_FIELDS } from './SequenceTargetingReagentForm';

/**
 * The detail page of the sequence targeting reagent named in the route. Its main Save writes the STR's name, STR type,
 * taxon, internal and obsolete, then each list with unsaved changes through the list's own endpoint; each list can
 * also be saved on its own. Delete offers to deprecate the STR or, once confirmed, deletes it, which the API refuses
 * for an STR in use.
 *
 * @returns {JSX.Element}
 */
export default function SequenceTargetingReagentDetailPage() {
	const identifier = useDetailIdentifier();
	const navigate = useNavigate();
	const { strState, strDispatch } = useSequenceTargetingReagentReducer();
	const { visibleFields, setVisibleFields, showAllFields, isVisible } = useFormFieldVisibility(
		'SequenceTargetingReagentDetail',
		STR_DETAIL_TOGGLEABLE_FIELDS
	);
	const strService = useMemo(() => new SequenceTargetingReagentService(), []);
	const toastSuccess = useRef(null);
	const toastError = useRef(null);
	const str = strState.sequenceTargetingReagent;
	const {
		subResources,
		saveDirty: saveSubResources,
		isDirty: subResourcesAreDirty,
		dirtySteps: dirtySubResourceSteps,
	} = useSequenceTargetingReagentSubResources(str?.id);
	const saveProgress = useSaveProgress();
	// The STR as the API last returned it, without the form's unsaved edits.
	const savedStr = useRef(null);

	const {
		isPending: getRequestIsLoading,
		data: strQueryData,
		error: strQueryError,
		isPlaceholderData: showsPreviousResponse,
	} = useQuery({
		queryKey: ['sequenceTargetingReagent', identifier],
		queryFn: () => strService.getSequenceTargetingReagent(identifier),
		placeholderData: (previousData) => previousData,
		refetchOnWindowFocus: false,
	});

	/**
	 * Shows an STR the API returned.
	 *
	 * @param {Object} [entity] the STR as the API returned it
	 */
	const showStr = (entity) => {
		if (!entity) return;
		savedStr.current = entity;
		strDispatch({ type: 'SET', value: entity });
	};

	useEffect(() => {
		showStr(strQueryData?.data?.entity);
		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [strQueryData]);

	const { isPending: strPutRequestIsLoading, mutateAsync: saveStr } = useMutation({
		mutationFn: (sequenceTargetingReagent) => strService.saveSequenceTargetingReagentDetail(sequenceTargetingReagent),
	});

	/**
	 * Marks a rejected STR's field errors on the form.
	 *
	 * @param {Object} error the rejected request's error
	 * @returns {string} the message describing the rejection
	 */
	const reportStrErrors = (error) => {
		try {
			processErrors(error?.response?.data, strDispatch, str);
		} catch (processingError) {
			console.error(processingError);
		}

		return errorMessageOf(error);
	};

	const handleSubmit = async (event) => {
		event.preventDefault();
		strDispatch({ type: 'SUBMIT' });

		saveProgress.begin([{ key: 'sequenceTargetingReagent', label: 'STR' }, ...dirtySubResourceSteps]);
		let strError = null;
		let subResourceOutcomes;
		try {
			saveProgress.start('sequenceTargetingReagent');
			try {
				const strResult = await saveStr(buildStrDetailPayload(str));
				showStr(strResult?.data?.entity);
			} catch (error) {
				strError = error;
			}
			saveProgress.settle('sequenceTargetingReagent', { isSuccess: !strError });

			// The lists are written whether or not the STR saved, so the errors of all of them are reported together.
			subResourceOutcomes = await saveSubResources(undefined, {
				onStart: saveProgress.start,
				onSettle: saveProgress.settle,
			});
		} finally {
			// Anything the save stopped before writing shows as not saved, and the overlay always closes.
			saveProgress.skipRemaining();
			saveProgress.finish();
		}
		const savedLabels = subResourceOutcomes.filter(({ outcome }) => outcome.isSuccess).map(({ label }) => label);
		const failedSubResources = subResourceOutcomes.filter(({ outcome }) => !outcome.isSuccess);
		const failureToast = ({ label }, detail) => ({
			life: 10000,
			severity: 'error',
			summary: `${capitalize(label)} not saved: `,
			detail,
			sticky: false,
		});

		if (strError) {
			const strMessage = reportStrErrors(strError);

			if (subResourceOutcomes.length === 0) {
				toastError.current.show([
					{ life: 7000, severity: 'error', summary: 'Page error: ', detail: strMessage, sticky: false },
				]);
			} else {
				toastError.current.show([
					{
						life: 10000,
						severity: 'error',
						summary: 'STR not saved: ',
						detail:
							savedLabels.length > 0
								? `${strMessage}. The ${new Intl.ListFormat('en').format(savedLabels)} were saved.`
								: strMessage,
						sticky: false,
					},
					...failedSubResources.map((failure) => failureToast(failure, failure.outcome.message)),
				]);
			}
			return;
		}

		if (failedSubResources.length > 0) {
			toastError.current.show(
				failedSubResources.map((failure) =>
					failureToast(failure, `${failure.outcome.message}. The STR's other changes were saved.`)
				)
			);
			return;
		}

		toastSuccess.current.show({ severity: 'success', summary: 'Successful', detail: 'STR Saved' });
	};

	/**
	 * Deprecates the STR as last saved, so the form's unsaved edits are not written with it. They stay on the form,
	 * which then shows the STR as obsolete. A refused deprecation leaves the form as it was.
	 */
	const deprecateStr = async () => {
		try {
			const result = await saveStr(buildStrDetailPayload({ ...savedStr.current, obsolete: true }));
			savedStr.current = result?.data?.entity ?? savedStr.current;
		} catch (error) {
			toastError.current.show([
				{
					life: 7000,
					severity: 'error',
					summary: 'STR not deprecated: ',
					detail: errorMessageOf(error),
					sticky: false,
				},
			]);
			return;
		}
		strDispatch({ type: 'EDIT', field: 'obsolete', value: true });
		toastSuccess.current.show({ severity: 'success', summary: 'Successful', detail: 'STR Deprecated' });
	};

	const deleteStr = async (id, strToDelete) => {
		const result = await strService.deleteSequenceTargetingReagent(strToDelete);
		// The dialog shows why the API refused.
		if (result.isError) return result.message ?? 'The STR was not deleted';
		navigate('/sequenceTargetingReagents');
		return null;
	};

	const { openDeleteOrDeprecateDialog, deleteOrDeprecateDialogs } = useDeleteOrDeprecateDialogs({
		deprecateOption: true,
		onDelete: deleteStr,
		onDeprecate: deprecateStr,
	});

	const pendingFields = getPendingStrFields(str, savedStr.current);
	const hasPendingEdits = pendingFields.size > 0 || subResourcesAreDirty;

	const loadedStr = strQueryData?.data?.entity;

	if (getRequestIsLoading || (showsPreviousResponse && !loadedStr) || (loadedStr && str?.id !== loadedStr.id))
		return (
			<div className="flex align-items-center justify-content-center h-screen">
				<ProgressSpinner />
			</div>
		);

	// The API answers an identifier no STR has with an empty response rather than an error. A failed refetch keeps the
	// STR already loaded, so the form stays up.
	if (!loadedStr)
		return (
			<DetailPageNotFound
				entityType="Sequence Targeting Reagent"
				identifier={identifier}
				listPath="/sequenceTargetingReagents"
				error={strQueryError}
			/>
		);

	return (
		<>
			<Toast ref={toastError} position="top-left" />
			<Toast ref={toastSuccess} position="top-right" />
			<SaveProgressOverlay isOpen={saveProgress.isOpen} steps={saveProgress.steps} />
			<LoadingOverlay isLoading={!!strPutRequestIsLoading && !saveProgress.isOpen} />
			<ErrorBoundary>
				<StickyHeader>
					<Splitter className="bg-primary-reverse border-none lg:h-5rem" gutterSize={0}>
						<SplitterPanel size={40} className="flex justify-content-start min-w-0 ml-5 py-3 ">
							<DetailPageHeading entityType="Sequence Targeting Reagent" entity={str} label={str?.name} />
						</SplitterPanel>
						<SplitterPanel size={30} className="flex align-items-center justify-content-end gap-2 py-3">
							<FormFieldVisibilityMenu
								toggleableFields={STR_DETAIL_TOGGLEABLE_FIELDS}
								visibleFields={visibleFields}
								setVisibleFields={setVisibleFields}
								showAllFields={showAllFields}
							/>
						</SplitterPanel>
						<SplitterPanel size={30} className="flex align-items-center justify-content-start gap-2 pl-2 py-3">
							<Button
								label="Save"
								icon="pi pi-check"
								severity="success"
								onClick={handleSubmit}
								disabled={!hasPendingEdits || saveProgress.isSaving}
							/>
							<NewStrButton />
							<CopyStrButton sourceIdentifier={getDetailIdentifier(str)} />
							<DeleteButton onClick={() => openDeleteOrDeprecateDialog(str.id, str)} />
						</SplitterPanel>
					</Splitter>
				</StickyHeader>
				<SaveProgressProvider value={saveProgress}>
					<SubResourcesProvider value={subResources}>
						<SequenceTargetingReagentForm
							state={strState}
							dispatch={strDispatch}
							isVisible={isVisible}
							pendingFields={pendingFields}
						/>
					</SubResourcesProvider>
				</SaveProgressProvider>
			</ErrorBoundary>
			{deleteOrDeprecateDialogs}
		</>
	);
}
