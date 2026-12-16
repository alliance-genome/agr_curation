import { useRef, useEffect, useMemo } from 'react';
import { Toast } from 'primereact/toast';
import { Splitter, SplitterPanel } from 'primereact/splitter';
import { Button } from 'primereact/button';
import { ProgressSpinner } from 'primereact/progressspinner';
import { useNavigate } from 'react-router-dom';
import { useDetailIdentifier } from '../../hooks/useDetailIdentifier';
import { useMutation, useQuery } from '@tanstack/react-query';
import { AffectedGenomicModelService } from '../../service/AffectedGenomicModelService';
import ErrorBoundary from '../../components/Error/ErrorBoundary';
import { useAGMReducer } from './useAGMReducer';
import { StickyHeader } from '../../components/StickyHeader';
import { DetailPageHeading } from '../../components/DetailPageHeading';
import { DetailPageNotFound } from '../../components/DetailPageNotFound';
import { LoadingOverlay } from '../../components/LoadingOverlay';
import { SaveProgressOverlay, SaveProgressProvider } from '../../components/SaveProgressOverlay';
import { SubResourcesProvider } from '../../components/SubResourcesContext';
import { useSaveProgress } from '../../hooks/useSaveProgress';
import { processErrors } from '../../utils/processErrors';
import { capitalize, errorMessageOf, getIdentifier } from '../../utils/utils';
import { useAgmSubResources } from './useAgmSubResources';
import { getPendingAgmFields } from './utils';
import { FormFieldVisibilityMenu, useFormFieldVisibility } from '../../components/FormFieldVisibility';
import { AGMForm, AGM_DETAIL_TOGGLEABLE_FIELDS } from './AGMForm';
import { CopyAGMButton, NewAGMButton } from './NewAGMButton';
import { useDeleteOrDeprecateDialogs } from '../../components/DeleteOrDeprecateDialogs';

export default function AffectedGenomicModelDetailPage() {
	const identifier = useDetailIdentifier();
	const navigate = useNavigate();
	const { agmState, agmDispatch } = useAGMReducer();
	const { visibleFields, setVisibleFields, showAllFields, isVisible } = useFormFieldVisibility(
		'AGMDetail',
		AGM_DETAIL_TOGGLEABLE_FIELDS
	);
	const agmService = useMemo(() => new AffectedGenomicModelService(), []);
	const toastSuccess = useRef(null);
	const toastError = useRef(null);
	const {
		subResources,
		saveDirty: saveSubResources,
		isDirty: subResourcesAreDirty,
		dirtySteps: dirtySubResourceSteps,
	} = useAgmSubResources(agmState.agm?.id);
	const saveProgress = useSaveProgress();
	// The AGM as the API last returned it, without the form's unsaved edits.
	const savedAgm = useRef(null);

	const {
		isPending: getRequestIsLoading,
		data: agmQueryData,
		error: agmQueryError,
		isPlaceholderData: showsPreviousResponse,
	} = useQuery({
		queryKey: ['agm', identifier],
		queryFn: () => agmService.getAGM(identifier),
		placeholderData: (previousData) => previousData,
		refetchOnWindowFocus: false,
	});

	/**
	 * Shows an AGM the API returned.
	 *
	 * @param {Object} [entity] the AGM as the API returned it
	 */
	const showAgm = (entity) => {
		if (!entity) return;
		savedAgm.current = entity;
		agmDispatch({ type: 'SET', value: entity });
	};

	useEffect(() => {
		showAgm(agmQueryData?.data?.entity);
		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [agmQueryData]);

	const { isPending: agmPutRequestIsLoading, mutateAsync: saveAgm } = useMutation({
		mutationFn: (agm) => agmService.saveAGMDetail(agm),
	});

	/**
	 * Marks a rejected AGM's field errors on the form.
	 *
	 * @param {Object} error the rejected request's error
	 * @returns {string} the message describing the rejection
	 */
	const reportAgmErrors = (error) => {
		try {
			processErrors(error?.response?.data, agmDispatch, agmState.agm);
		} catch (processingError) {
			console.error(processingError);
		}

		return errorMessageOf(error);
	};

	const handleSubmit = async (event) => {
		event.preventDefault();
		agmDispatch({ type: 'SUBMIT' });

		saveProgress.begin([{ key: 'agm', label: 'AGM' }, ...dirtySubResourceSteps]);
		let agmError = null;
		let subResourceOutcomes;
		try {
			saveProgress.start('agm');
			try {
				const result = await saveAgm(agmState.agm);
				showAgm(result?.data?.entity);
			} catch (error) {
				agmError = error;
			}
			saveProgress.settle('agm', { isSuccess: !agmError });

			// The lists are written whether or not the AGM saved, so the errors of all of them are reported together.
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

		if (agmError) {
			const agmMessage = reportAgmErrors(agmError);

			if (subResourceOutcomes.length === 0) {
				toastError.current.show([
					{ life: 7000, severity: 'error', summary: 'Page error: ', detail: agmMessage, sticky: false },
				]);
			} else {
				toastError.current.show([
					{
						life: 10000,
						severity: 'error',
						summary: 'AGM not saved: ',
						detail:
							savedLabels.length > 0
								? `${agmMessage}. The ${new Intl.ListFormat('en').format(savedLabels)} were saved.`
								: agmMessage,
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
					failureToast(failure, `${failure.outcome.message}. The AGM's other changes were saved.`)
				)
			);
			return;
		}

		toastSuccess.current.show({ severity: 'success', summary: 'Successful', detail: 'AGM Saved' });
	};

	/**
	 * Deprecates the AGM as last saved, so the form's unsaved edits, including those to the lists written through
	 * their own sub-resources, are not written with it. They stay on the form,
	 * which then shows the AGM as obsolete; a refused deprecation leaves the form as it was.
	 */
	const deprecateAgm = async () => {
		try {
			const result = await saveAgm({ ...savedAgm.current, obsolete: true });
			savedAgm.current = result?.data?.entity;
		} catch (error) {
			toastError.current.show([
				{
					life: 7000,
					severity: 'error',
					summary: 'AGM not deprecated: ',
					detail: errorMessageOf(error),
					sticky: false,
				},
			]);
			return;
		}
		agmDispatch({ type: 'EDIT', field: 'obsolete', value: true });
		toastSuccess.current.show({ severity: 'success', summary: 'Successful', detail: 'AGM Deprecated' });
	};

	const deleteAgm = async (id, agm) => {
		const result = await agmService.deleteAGM(agm);
		if (result.isError) {
			toastError.current.show([
				{ life: 7000, severity: 'error', summary: `Could not delete AGM ${getIdentifier(agm)}`, sticky: false },
			]);
			return result.message ? result.message : null;
		}
		navigate('/agms');
		return null;
	};

	const { openDeleteOrDeprecateDialog, deleteOrDeprecateDialogs } = useDeleteOrDeprecateDialogs({
		deprecateOption: true,
		onDelete: deleteAgm,
		onDeprecate: deprecateAgm,
	});

	const pendingFields = getPendingAgmFields(agmState.agm, savedAgm.current);
	const hasPendingEdits = pendingFields.size > 0 || subResourcesAreDirty;

	const loadedAgm = agmQueryData?.data?.entity;

	if (getRequestIsLoading || (showsPreviousResponse && !loadedAgm) || (loadedAgm && agmState.agm?.id !== loadedAgm.id))
		return (
			<div className="flex align-items-center justify-content-center h-screen">
				<ProgressSpinner />
			</div>
		);

	// The API answers an identifier no AGM has with an empty response rather than an error. A failed refetch keeps
	// the AGM already loaded, so the form stays up.
	if (!loadedAgm)
		return <DetailPageNotFound entityType="AGM" identifier={identifier} listPath="/agms" error={agmQueryError} />;

	return (
		<>
			<Toast ref={toastError} position="top-left" />
			<Toast ref={toastSuccess} position="top-right" />
			<SaveProgressOverlay isOpen={saveProgress.isOpen} steps={saveProgress.steps} />
			<LoadingOverlay isLoading={!!agmPutRequestIsLoading && !saveProgress.isOpen} />
			<ErrorBoundary>
				<StickyHeader>
					<Splitter className="bg-primary-reverse border-none lg:min-h-5rem" gutterSize={0}>
						<SplitterPanel size={40} className="flex justify-content-start min-w-0 ml-5 py-3 ">
							<DetailPageHeading
								entityType="AGM"
								entity={agmState.agm}
								label={agmState.agm?.agmFullName?.displayText}
							/>
						</SplitterPanel>
						<SplitterPanel size={30} className="flex align-items-center justify-content-end gap-2 py-3">
							<FormFieldVisibilityMenu
								toggleableFields={AGM_DETAIL_TOGGLEABLE_FIELDS}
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
								disabled={!hasPendingEdits || agmPutRequestIsLoading || saveProgress.isSaving}
							/>
							<NewAGMButton className="p-button-text" />
							<CopyAGMButton
								className="p-button-text"
								sourceIdentifier={agmState.agm?.curie || getIdentifier(agmState.agm) || identifier}
							/>
							<Button
								label="Delete"
								icon="pi pi-trash"
								className="p-button-text"
								disabled={!agmState.agm?.id}
								onClick={() => openDeleteOrDeprecateDialog(agmState.agm.id, agmState.agm)}
							/>
						</SplitterPanel>
					</Splitter>
				</StickyHeader>
				<SaveProgressProvider value={saveProgress}>
					<SubResourcesProvider value={subResources}>
						<AGMForm state={agmState} dispatch={agmDispatch} isVisible={isVisible} pendingFields={pendingFields} />
					</SubResourcesProvider>
				</SaveProgressProvider>
			</ErrorBoundary>
			{deleteOrDeprecateDialogs}
		</>
	);
}
