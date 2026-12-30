import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { fieldInput, fieldRow } from '../../../tools/jest/detailFieldTestUtils';
import { confirmDeletion, PAGE_LOAD_WAIT, renderAtStrRoute, storedStr } from './strDetailTestUtils';

const {
	getSequenceTargetingReagent,
	saveSequenceTargetingReagentDetail,
	deleteSequenceTargetingReagent,
	getRows,
	replaceRows,
	navigate,
} = vi.hoisted(() => ({
	getSequenceTargetingReagent: vi.fn(),
	saveSequenceTargetingReagentDetail: vi.fn(),
	deleteSequenceTargetingReagent: vi.fn(),
	getRows: vi.fn(),
	replaceRows: vi.fn(),
	navigate: vi.fn(),
}));

vi.mock('../../../service/SequenceTargetingReagentService', async () =>
	(await import('./strDetailTestUtils')).mockStrService({
		getSequenceTargetingReagent,
		saveSequenceTargetingReagentDetail,
		deleteSequenceTargetingReagent,
	})
);
vi.mock('../../../service/SequenceTargetingReagentSubResourceService', async () =>
	(await import('./strDetailTestUtils')).mockStrSubResourceService({ getRows, replaceRows })
);
vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService({
		search: () => Promise.resolve({ results: [], totalResults: 0 }),
	})
);
vi.mock('../../../service/ResourceDescriptorService', async () =>
	(await import('../../genesPage/__tests__/geneServiceMocks')).mockResourceDescriptorService()
);
vi.mock('../../../service/useControlledVocabularyService');
vi.mock('../../../service/useVocabularyTermSetService');
vi.mock('react-router-dom', async (importOriginal) => ({
	...(await importOriginal()),
	useNavigate: () => navigate,
}));

const SequenceTargetingReagentDetailPage = (await import('../SequenceTargetingReagentDetailPage')).default;

const openDialog = async (user) => {
	renderAtStrRoute(<SequenceTargetingReagentDetailPage />);
	await waitFor(() => expect(fieldInput('Name')).toHaveValue('MO1-pax6a'), PAGE_LOAD_WAIT);
	await user.click(screen.getByRole('button', { name: 'Delete' }));
};

const deprecate = async (user) => {
	const dialog = await screen.findByRole('dialog', { name: 'Confirm Deletion' });
	await user.click(within(dialog).getByRole('button', { name: 'Deprecate' }));
};

describe('<SequenceTargetingReagentDetailPage /> deletion', { timeout: 30000 }, () => {
	beforeEach(() => {
		window.localStorage.removeItem('SequenceTargetingReagentDetailFormSettings');
		[
			getSequenceTargetingReagent,
			saveSequenceTargetingReagentDetail,
			deleteSequenceTargetingReagent,
			getRows,
			replaceRows,
			navigate,
		].forEach((stub) => stub.mockReset());
		getSequenceTargetingReagent.mockResolvedValue({ data: { entity: storedStr } });
		getRows.mockResolvedValue({ data: { entities: [] } });
		saveSequenceTargetingReagentDetail.mockImplementation((str) => Promise.resolve({ data: { entity: str } }));
		deleteSequenceTargetingReagent.mockResolvedValue({ isSuccess: true, isError: false });
	});

	it('deletes the STR once confirmed, and returns to the STR table', async () => {
		const user = userEvent.setup();
		await openDialog(user);

		expect(deleteSequenceTargetingReagent).not.toHaveBeenCalled();
		await confirmDeletion(user);

		await waitFor(() => expect(navigate).toHaveBeenCalledWith('/sequenceTargetingReagents'));
		expect(deleteSequenceTargetingReagent).toHaveBeenCalledTimes(1);
		expect(deleteSequenceTargetingReagent.mock.calls[0][0]).toMatchObject({ id: storedStr.id, curie: storedStr.curie });
	});

	it('stays on the page and shows why an STR in use was not deleted', async () => {
		const message = 'STR is in use and cannot be deleted: STR is used by AGM(s)';
		deleteSequenceTargetingReagent.mockResolvedValue({ isSuccess: false, isError: true, message });
		const user = userEvent.setup();
		await openDialog(user);
		await confirmDeletion(user);

		const errorDialog = await screen.findByRole('dialog', { name: 'Deletion Error' });
		expect(within(errorDialog).getByText(message)).toBeInTheDocument();
		expect(navigate).not.toHaveBeenCalled();
	});

	it('deprecates the STR as last saved, and keeps unsaved edits on the form', async () => {
		const user = userEvent.setup();
		renderAtStrRoute(<SequenceTargetingReagentDetailPage />);
		await waitFor(() => expect(fieldInput('Name')).toHaveValue('MO1-pax6a'), PAGE_LOAD_WAIT);
		await user.type(fieldInput('Name'), '-edited');
		await user.click(screen.getByRole('button', { name: 'Delete' }));
		await deprecate(user);

		expect(await screen.findByText('STR Deprecated')).toBeInTheDocument();
		expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1);
		expect(saveSequenceTargetingReagentDetail.mock.calls[0][0]).toMatchObject({
			id: storedStr.id,
			name: 'MO1-pax6a',
			obsolete: true,
		});
		expect(fieldInput('Name')).toHaveValue('MO1-pax6a-edited');
		expect(within(fieldRow('Obsolete')).getByRole('combobox')).toHaveTextContent('true');
		expect(deleteSequenceTargetingReagent).not.toHaveBeenCalled();
	});

	it('reports a deprecation the API refuses', async () => {
		saveSequenceTargetingReagentDetail.mockRejectedValue({
			response: { status: 400, data: { errorMessage: 'Could not update STR' } },
		});
		const user = userEvent.setup();
		await openDialog(user);
		await deprecate(user);

		expect(await screen.findByText('Could not update STR')).toBeInTheDocument();
		expect(screen.queryByText('STR Deprecated')).not.toBeInTheDocument();
	});
});
