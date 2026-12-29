import { BrowserRouter } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { editFirstClosedRow } from '../../../components/GenericDataTable/__tests__/genericDataTableTestUtils';

const { annotations, saveDiseaseAnnotation } = vi.hoisted(() => ({
	// Gene annotations, the only type with an SGD Strain Background editor
	annotations: [1, 2].map((id) => ({
		id,
		type: 'GeneDiseaseAnnotation',
		uniqueId: `annotation ${id}`,
		diseaseAnnotationSubject: {
			type: 'Gene',
			primaryExternalId: 'SGD:S000000001',
			geneSymbol: { displayText: 'ABC1', formatText: 'ABC1' },
		},
		sgdStrainBackground: {
			type: 'AffectedGenomicModel',
			primaryExternalId: 'SGD:S000000002',
			agmFullName: { displayText: 'S288C', formatText: 'S288C' },
		},
		internal: false,
		obsolete: false,
	})),
	saveDiseaseAnnotation: vi.fn(),
}));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn((endpoint) =>
			Promise.resolve(
				endpoint === 'disease-annotation'
					? { results: structuredClone(annotations), totalResults: annotations.length }
					: { results: [], totalResults: 0 }
			)
		);
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

vi.mock('../../../service/DiseaseAnnotationService', () => ({
	DiseaseAnnotationService: class {
		saveDiseaseAnnotation = saveDiseaseAnnotation;
	},
}));

vi.mock('../../../service/PersonSettingsService', () => ({
	PersonSettingsService: class {
		getUserSettings = vi.fn(() => Promise.resolve({}));
		saveUserSettings = vi.fn(() => Promise.resolve({}));
	},
}));

vi.mock('../../../service/useVocabularyTermSetService');
vi.mock('../../../service/useControlledVocabularyService');

const { DiseaseAnnotationsTable } = await import('../DiseaseAnnotationsTable');

const NOT_PICKED = 'Must select from autosuggest';

const renderTable = async () => {
	renderWithClient(
		<BrowserRouter>
			<DiseaseAnnotationsTable />
		</BrowserRouter>
	);
	await screen.findAllByRole('button', { name: 'Edit row' }, { timeout: 5000 });
};

/** Types text into a column's field in the first row without picking a suggestion. */
const typeInFirstRow = async (user, header, text) => {
	const [titleRow, , firstRow] = screen.getAllByRole('row');
	const columnIndex = [...titleRow.children].findIndex((titleCell) => titleCell.textContent === header);
	const field = within(firstRow.children[columnIndex]).getByRole('combobox');
	await user.clear(field);
	await user.type(field, text);
};

const expectEditMode = (isInEditMode) =>
	waitFor(() => {
		expect(screen.queryAllByRole('button', { name: 'Next Page' })).toHaveLength(isInEditMode ? 0 : 1);

		const filterFields = within(screen.getAllByRole('row')[1]).getAllByRole('textbox');
		expect(filterFields.every((filterField) => filterField.disabled === isInEditMode)).toBe(true);
	});

describe('<DiseaseAnnotationsTable /> edit mode', { timeout: 60000 }, () => {
	beforeEach(() => {
		window.localStorage.clear();
		saveDiseaseAnnotation.mockReset();
		saveDiseaseAnnotation.mockResolvedValue({ data: {} });
	});

	it.each(['Subject', 'SGD Strain Background'])(
		'lasts while a row with an unpicked %s cannot be saved, until it is cancelled',
		async (header) => {
			const user = userEvent.setup();
			await renderTable();
			await expectEditMode(false);

			await editFirstClosedRow(user);
			await typeInFirstRow(user, header, 'unpicked');
			await user.click(screen.getByRole('button', { name: 'Save row' }));

			expect(await screen.findByText(NOT_PICKED)).toBeInTheDocument();
			expect(screen.getByRole('button', { name: 'Cancel row edit' })).toBeInTheDocument();
			await expectEditMode(true);
			expect(saveDiseaseAnnotation).not.toHaveBeenCalled();

			await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
			await expectEditMode(false);
		}
	);

	it('ends when a row that passes the check is saved', async () => {
		const user = userEvent.setup();
		await renderTable();

		await editFirstClosedRow(user);
		await expectEditMode(true);
		await user.click(screen.getByRole('button', { name: 'Save row' }));

		await expectEditMode(false);
		expect(screen.queryByText(NOT_PICKED)).toBeNull();
		await waitFor(() => expect(saveDiseaseAnnotation).toHaveBeenCalledTimes(1));
		expect(saveDiseaseAnnotation.mock.calls[0][0]).toMatchObject({ id: 1 });
	});
});
