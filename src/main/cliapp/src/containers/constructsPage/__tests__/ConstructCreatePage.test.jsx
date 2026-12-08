import React from 'react';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { BrowserRouter } from 'react-router-dom';
import { renderWithClient } from '../../../tools/jest/utils';
import { SUCCESS_HOLD_MS } from '../../../hooks/useSaveProgress';
import { getCellByHeader } from '../../allelesPage/__tests__/alleleFormTestUtils';
import { setLocalStorage } from '../../../tools/jest/setupTests';

const { createConstruct, saveConstructDetail, replaceRows, navigate } = vi.hoisted(() => ({
	createConstruct: vi.fn(),
	saveConstructDetail: vi.fn(),
	replaceRows: vi.fn(),
	navigate: vi.fn(),
}));

vi.mock('../../../service/ConstructService', async () =>
	(await import('./constructServiceMocks')).mockConstructService({ createConstruct, saveConstructDetail })
);
vi.mock('../../../service/ConstructSubResourceService', async () =>
	(await import('./constructServiceMocks')).mockConstructSubResourceService({ replaceRows })
);
vi.mock('react-router-dom', async (importOriginal) => ({
	...(await importOriginal()),
	useNavigate: () => navigate,
}));

const ConstructCreatePage = (await import('../ConstructCreatePage')).default;

// each wait follows a stubbed call through a full render of the form, which can outlast the default under load
const FORM_LOAD_WAIT = { timeout: 5000 };
// a save that succeeds holds its progress on screen before the page moves on
const NAVIGATION_WAIT = { timeout: SUCCESS_HOLD_MS + 2000 };

// The construct as the API returns it from create: its own ids and minted curie on it and on its symbol.
const createdConstruct = {
	id: 4242,
	curie: 'AGRKB:102000000000042',
	type: 'Construct',
	placeholder: false,
	internal: true,
	obsolete: false,
	constructSymbol: {
		id: 51,
		displayText: 'Tg(abc)',
		formatText: 'Tg(abc)',
		nameType: { name: 'nomenclature_symbol' },
		internal: false,
	},
};

const renderPage = () =>
	renderWithClient(
		<BrowserRouter>
			<ConstructCreatePage />
		</BrowserRouter>
	);

const heading = (name) => screen.queryByRole('heading', { name });
const section = (name) => screen.getByRole('heading', { name }).closest('.grid').parentElement;
const button = (name) => screen.getByRole('button', { name });

const typeSymbol = async (user, text) => {
	await user.type(within(section(/Symbol/)).getAllByRole('textbox')[0], text);
};

const addSecondaryId = async (user, secondaryId) => {
	await user.click(button('Add Secondary ID'));
	await user.type(within(section('Secondary IDs')).getAllByRole('textbox')[0], secondaryId);
};

describe('<ConstructCreatePage />', { timeout: 60000 }, () => {
	beforeEach(() => {
		window.localStorage.removeItem('ConstructCreateFormSettings');
		[createConstruct, saveConstructDetail, replaceRows, navigate].forEach((stub) => stub.mockReset());
		createConstruct.mockResolvedValue({ data: { entity: createdConstruct } });
		saveConstructDetail.mockResolvedValue({ data: { entity: createdConstruct } });
		replaceRows.mockImplementation((path, constructId, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	it('renders the create form rather than the detail fields', async () => {
		renderPage();

		expect(heading('Add Construct')).toBeInTheDocument();
		await waitFor(() => expect(heading('Cassettes')).toBeInTheDocument(), FORM_LOAD_WAIT);
		['Synonyms', 'Secondary IDs', 'Related Notes', 'References', 'Placeholder', 'Internal'].forEach((name) =>
			expect(heading(name)).toBeInTheDocument()
		);
		['Curie', 'Unique ID', 'Data Provider', 'Date Created', 'Obsolete'].forEach((name) =>
			expect(heading(name)).not.toBeInTheDocument()
		);
		['Clear', 'Cancel', 'Save & Close', 'Save & Add Another', 'Show all fields'].forEach((name) =>
			expect(button(name)).toBeInTheDocument()
		);
		expect(screen.queryByRole('button', { name: /^Save$/ })).not.toBeInTheDocument();
	});

	it('posts a new construct and opens it once saved', async () => {
		const user = userEvent.setup();
		renderPage();

		await typeSymbol(user, 'Tg(abc)');
		await user.click(button('Save & Close'));

		await waitFor(() => expect(createConstruct).toHaveBeenCalledTimes(1));
		const [payload] = createConstruct.mock.calls[0];
		expect(payload.type).toBe('Construct');
		expect(payload.id).toBeUndefined();
		expect(payload.constructSymbol.displayText).toBe('Tg(abc)');
		expect(await screen.findByText(`Construct ${createdConstruct.curie} created`)).toBeInTheDocument();
		await waitFor(() => expect(navigate).toHaveBeenCalledWith(`/construct/${createdConstruct.curie}`), NAVIGATION_WAIT);
		expect(replaceRows).not.toHaveBeenCalled();
	});

	it('shows the messages the API returns for a construct it rejects, and stays on the page', async () => {
		const user = userEvent.setup();
		createConstruct.mockRejectedValue({
			response: {
				status: 400,
				data: {
					errorMessage: 'Cound not create Construct',
					errorMessages: { uniqueId: 'Non-unique value' },
				},
			},
		});
		renderPage();

		await typeSymbol(user, 'Tg(abc)');
		await user.click(button('Save & Close'));

		expect(await screen.findByText('Cound not create Construct')).toBeInTheDocument();
		expect(screen.getByText('A construct with this symbol and name already exists')).toBeInTheDocument();
		expect(navigate).not.toHaveBeenCalled();
	});

	it("writes the edited lists to the new construct's id", async () => {
		const user = userEvent.setup();
		renderPage();

		await typeSymbol(user, 'Tg(abc)');
		await addSecondaryId(user, 'ZFIN:ZDB-TGCONSTRCT-000000-1');
		await user.click(button('Save & Close'));

		await waitFor(() =>
			expect(replaceRows).toHaveBeenCalledWith('secondaryids', createdConstruct.id, ['ZFIN:ZDB-TGCONSTRCT-000000-1'])
		);
		await waitFor(() => expect(navigate).toHaveBeenCalledWith(`/construct/${createdConstruct.curie}`), NAVIGATION_WAIT);
	});

	it('keeps the curator on the page when a list fails, and saving again updates the construct rather than creating another', async () => {
		const user = userEvent.setup();
		replaceRows.mockRejectedValueOnce({
			response: { status: 400, data: { errorMessage: 'Could not update secondary IDs' } },
		});
		renderPage();

		await typeSymbol(user, 'Tg(abc)');
		await addSecondaryId(user, 'ZFIN:ZDB-TGCONSTRCT-000000-1');
		await user.click(button('Save & Close'));

		expect(await screen.findByText(/Construct AGRKB:102000000000042 was created/)).toBeInTheDocument();
		expect(navigate).not.toHaveBeenCalled();

		await waitFor(() => expect(button('Save & Close')).toBeEnabled());
		await user.click(button('Save & Close'));

		await waitFor(() => expect(saveConstructDetail).toHaveBeenCalledTimes(1));
		expect(saveConstructDetail.mock.calls[0][0].id).toBe(createdConstruct.id);
		expect(createConstruct).toHaveBeenCalledTimes(1);
		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2));
		await waitFor(() => expect(navigate).toHaveBeenCalledWith(`/construct/${createdConstruct.curie}`), NAVIGATION_WAIT);
	});

	it('keeps the saved values and rows on Save & Add Another, and creates the next construct from them without their ids', async () => {
		const user = userEvent.setup();
		replaceRows.mockImplementation((path, constructId, rows) => Promise.resolve({ data: { entities: rows } }));
		renderPage();

		await typeSymbol(user, 'Tg(abc)');
		await addSecondaryId(user, 'ZFIN:ZDB-TGCONSTRCT-000000-1');
		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(1));
		expect(navigate).not.toHaveBeenCalled();
		await waitFor(() => expect(button('Save & Add Another')).toBeEnabled());

		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(createConstruct).toHaveBeenCalledTimes(2));
		const [nextConstruct] = createConstruct.mock.calls[1];
		expect(nextConstruct.id).toBeUndefined();
		expect(nextConstruct.curie).toBeUndefined();
		expect(nextConstruct.constructSymbol.id).toBeUndefined();
		expect(nextConstruct.constructSymbol.displayText).toBe('Tg(abc)');
		expect(nextConstruct.internal).toBe(true);
		expect(saveConstructDetail).not.toHaveBeenCalled();
		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2));
		expect(replaceRows.mock.calls[1]).toEqual(['secondaryids', createdConstruct.id, ['ZFIN:ZDB-TGCONSTRCT-000000-1']]);
	});

	it('leaves the values of hidden fields behind on Save & Add Another', async () => {
		setLocalStorage('ConstructCreateFormSettings', {
			selectedFormFields: ['Synonyms', 'Secondary IDs', 'Cassettes', 'Related Notes', 'References', 'Placeholder'],
			orderedFormFields: [
				'Name',
				'Synonyms',
				'Secondary IDs',
				'Cassettes',
				'Related Notes',
				'References',
				'Placeholder',
				'Internal',
			],
			formSettingsKeyName: 'ConstructCreateFormSettings',
		});
		createConstruct.mockResolvedValue({
			data: { entity: { ...createdConstruct, constructFullName: { id: 52, displayText: 'abc', formatText: 'abc' } } },
		});
		const user = userEvent.setup();
		renderPage();

		await waitFor(() => expect(heading('Cassettes')).toBeInTheDocument(), FORM_LOAD_WAIT);
		expect(heading('Name')).not.toBeInTheDocument();
		expect(heading('Internal')).not.toBeInTheDocument();
		await typeSymbol(user, 'Tg(abc)');
		await user.click(button('Save & Add Another'));
		await waitFor(() => expect(createConstruct).toHaveBeenCalledTimes(1));
		await waitFor(() => expect(button('Save & Add Another')).toBeEnabled());

		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(createConstruct).toHaveBeenCalledTimes(2));
		const [nextConstruct] = createConstruct.mock.calls[1];
		expect(nextConstruct.constructSymbol.displayText).toBe('Tg(abc)');
		expect(nextConstruct.constructFullName).toBeNull();
		expect(nextConstruct.internal).toBe(false);
	});

	it('clears the form', async () => {
		const user = userEvent.setup();
		renderPage();

		await typeSymbol(user, 'Tg(abc)');
		await addSecondaryId(user, 'ZFIN:ZDB-TGCONSTRCT-000000-1');
		await user.click(button('Clear'));

		await waitFor(() =>
			['Display Text', 'Format Text'].forEach((header) =>
				expect(getCellByHeader(section(/Symbol/), header).querySelector('input')).toHaveValue('')
			)
		);
		expect(within(section('Secondary IDs')).queryByRole('table')).not.toBeInTheDocument();
	});

	it('returns to the constructs table on cancel', async () => {
		const user = userEvent.setup();
		renderPage();

		await user.click(button('Cancel'));

		expect(navigate).toHaveBeenCalledWith('/constructs');
	});
});
