import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { screen, within } from '@testing-library/react';
import { renderWithClient } from '../../../tools/jest/utils';

// Each wait follows a stubbed call through a full render of the page, which can outlast the default under load.
export const PAGE_LOAD_WAIT = { timeout: 5000 };

export const IDENTIFIER = 'ZFIN:ZDB-MRPHLNO-041217-5';

export const storedStr = {
	type: 'SequenceTargetingReagent',
	id: 7,
	curie: 'AGRKB:105000000000007',
	primaryExternalId: IDENTIFIER,
	name: 'MO1-pax6a',
	strType: { curie: 'SO:0000034', name: 'morpholino_oligo' },
	taxon: { curie: 'NCBITaxon:7955', name: 'Danio rerio' },
	dataProvider: { abbreviation: 'ZFIN' },
	createdBy: { uniqueId: 'ZFIN:CURATOR' },
	internal: false,
	obsolete: false,
};

/**
 * Module factories for the services the STR detail and create pages build, for `vi.mock`. Each test file makes its own
 * hoisted `vi.mock` call that loads these inside the factory.
 *
 * @param {Object} functions
 * @param {Function} [functions.getSequenceTargetingReagent]
 * @param {Function} [functions.createSequenceTargetingReagent]
 * @param {Function} [functions.saveSequenceTargetingReagentDetail]
 * @param {Function} [functions.deleteSequenceTargetingReagent]
 * @returns {Object} the mocked `SequenceTargetingReagentService` module
 */
export const mockStrService = ({
	getSequenceTargetingReagent,
	createSequenceTargetingReagent,
	saveSequenceTargetingReagentDetail,
	deleteSequenceTargetingReagent,
}) => ({
	SequenceTargetingReagentService: class {
		getSequenceTargetingReagent = getSequenceTargetingReagent;
		createSequenceTargetingReagent = createSequenceTargetingReagent;
		saveSequenceTargetingReagentDetail = saveSequenceTargetingReagentDetail;
		deleteSequenceTargetingReagent = deleteSequenceTargetingReagent;
	},
});

/**
 * Routes each list's reads and writes to `getRows(path, strId)` and `replaceRows(path, strId, rows)`.
 *
 * @param {Object} functions
 * @param {Function} [functions.getRows]
 * @param {Function} functions.replaceRows
 * @returns {Object} the mocked `SequenceTargetingReagentSubResourceService` module
 */
export const mockStrSubResourceService = ({ getRows, replaceRows }) => ({
	SequenceTargetingReagentSubResourceService: class {
		getList = (strId, path) => getRows(path, strId);
		replaceList = (strId, path, rows) => replaceRows(path, strId, rows);
	},
});

/**
 * Renders the detail page at the stored STR's route, so it reads the identifier from the path.
 *
 * @param {React.ReactElement} page
 * @returns {Object} the render result
 */
export const renderAtStrRoute = (page) =>
	renderWithClient(
		<MemoryRouter initialEntries={[`/sequencetargetingreagent/${IDENTIFIER}`]}>
			<Routes>
				<Route path="/sequencetargetingreagent/:identifier" element={page} />
			</Routes>
		</MemoryRouter>
	);

/**
 * Finds a section of the page by its heading.
 *
 * @param {string} name a section's heading
 * @returns {HTMLElement} the section under it
 */
export const section = (name) => screen.getByRole('heading', { name }).closest('.grid').parentElement;

/**
 * Confirms, in the open deletion dialog, that the STR may be deleted, and deletes it.
 *
 * @param {Object} user a user-event instance
 */
export const confirmDeletion = async (user) => {
	const dialog = await screen.findByRole('dialog', { name: 'Confirm Deletion' });
	expect(within(dialog).getByRole('button', { name: 'Delete' })).toBeDisabled();
	await user.click(within(dialog).getByRole('checkbox'));
	await user.click(within(dialog).getByRole('button', { name: 'Delete' }));
};
