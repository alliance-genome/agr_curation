import React from 'react';
import { act, fireEvent, screen, within } from '@testing-library/react';
import { renderWithClient } from '../../../tools/jest/utils';
import { AlleleForm, ALLELE_CREATE_TOGGLEABLE_FIELDS, ALLELE_DETAIL_TOGGLEABLE_FIELDS } from '../AlleleForm';
import { useAlleleReducer } from '../useAlleleReducer';
import { useAlleleSubResources } from '../useAlleleSubResources';
import { SubResourcesProvider } from '../../../components/SubResourcesContext';
import { ALLELE_SUB_RESOURCES } from '../constants';

const alwaysVisible = () => true;

// AlleleForm reads reducer state, so drive it through the real reducer rather than a literal. A test that passes
// `handle` gets the lists the form shows on `handle.subResources`.
const AlleleFormHarness = ({ mode, handle }) => {
	const { alleleState, alleleDispatch } = useAlleleReducer();
	const { subResources } = useAlleleSubResources();
	if (handle) handle.subResources = subResources;
	return (
		<SubResourcesProvider value={subResources}>
			<AlleleForm state={alleleState} dispatch={alleleDispatch} isVisible={alwaysVisible} mode={mode} />
		</SubResourcesProvider>
	);
};

const heading = (name) => screen.queryByRole('heading', { name });

describe('<AlleleForm />', () => {
	describe('detail mode', () => {
		it('Renders the fields the server assigns', async () => {
			await renderWithClient(<AlleleFormHarness mode="detail" />);

			expect(heading('Curie')).toBeInTheDocument();
			expect(heading('Updated By')).toBeInTheDocument();
			expect(heading('Date Updated')).toBeInTheDocument();
			expect(heading('Created By')).toBeInTheDocument();
			expect(heading('Date Created')).toBeInTheDocument();
		});

		it('Renders the identifiers read only', async () => {
			await renderWithClient(<AlleleFormHarness mode="detail" />);

			expect(heading('Primary External ID')).toBeInTheDocument();
			expect(screen.queryByLabelText('primaryExternalId')).not.toBeInTheDocument();
			expect(screen.queryByLabelText('modInternalId')).not.toBeInTheDocument();
		});

		// Each list gets a different number of rows, so a section showing another list's rows shows the wrong count.
		it.each([
			[
				'Synonyms',
				'alleleSynonyms',
				1,
				{ displayText: 'syn', formatText: 'syn', nameType: { name: 'systematic_name' } },
			],
			['Secondary IDs', 'alleleSecondaryIds', 2, { secondaryId: 'WB:WBVar0001' }],
			[
				'Nomenclature Events',
				'alleleNomenclatureEvents',
				3,
				{ obsolete: false, nomenclatureEvent: { name: 'data_merged' } },
			],
			['Mutation Types', 'alleleMutationTypes', 4, { mutationTypes: [{ curie: 'SO:0001', name: 'point_mutation' }] }],
			['Functional Impacts', 'alleleFunctionalImpacts', 5, { functionalImpacts: [{ name: 'amorph' }] }],
			['Inheritance Modes', 'alleleInheritanceModes', 6, { inheritanceMode: { name: 'dominant' } }],
			['Related Notes', 'relatedNotes', 7, { freeText: 'note', noteType: { name: 'comment' } }],
		])('Shows the %s section with its own rows and its own save', async (title, type, rowCount, row) => {
			const handle = {};
			await renderWithClient(<AlleleFormHarness mode="detail" handle={handle} />);

			const rows = Array.from({ length: rowCount }, (unusedRow, index) => ({ ...row, id: index + 1, internal: false }));
			await act(async () => {
				handle.subResources[type].setRows(await ALLELE_SUB_RESOURCES[type].prepare(rows));
			});

			const section = screen.getByRole('heading', { name: title }).closest('.grid').parentElement;
			expect(within(section).getAllByRole('row').slice(1)).toHaveLength(rowCount);
			expect(within(section).getByRole('button', { name: `Save ${title}` })).toBeInTheDocument();
		});

		it('Defaults to detail mode when no mode is given', async () => {
			await renderWithClient(<AlleleFormHarnessWithoutMode />);

			expect(heading('Curie')).toBeInTheDocument();
			expect(screen.queryByLabelText('primaryExternalId')).not.toBeInTheDocument();
		});
	});

	describe('create mode', () => {
		it('Drops the fields the server assigns', async () => {
			await renderWithClient(<AlleleFormHarness mode="create" />);

			expect(heading('Curie')).not.toBeInTheDocument();
			expect(heading('Updated By')).not.toBeInTheDocument();
			expect(heading('Date Updated')).not.toBeInTheDocument();
			expect(heading('Created By')).not.toBeInTheDocument();
			expect(heading('Date Created')).not.toBeInTheDocument();
		});

		it('Drops both MOD identifiers', async () => {
			await renderWithClient(<AlleleFormHarness mode="create" />);

			// the allele is identified by the curie the API mints
			expect(heading('Primary External ID')).not.toBeInTheDocument();
			expect(screen.queryByLabelText('primaryExternalId')).not.toBeInTheDocument();
			expect(heading('MOD Internal ID')).not.toBeInTheDocument();
			expect(screen.queryByLabelText('modInternalId')).not.toBeInTheDocument();
		});

		it('Offers no section saves, which need an allele to save against', async () => {
			await renderWithClient(<AlleleFormHarness mode="create" />);

			expect(screen.queryByRole('button', { name: /Save References/ })).not.toBeInTheDocument();
			expect(screen.queryByRole('button', { name: /Save Cross References/ })).not.toBeInTheDocument();
			expect(screen.queryByRole('button', { name: /Save Gene Associations/ })).not.toBeInTheDocument();
			expect(screen.getByRole('button', { name: 'Add Reference' })).toBeInTheDocument();
			expect(screen.getByRole('button', { name: 'Add Cross Reference' })).toBeInTheDocument();
			expect(screen.getByRole('button', { name: 'Add Gene Association' })).toBeInTheDocument();
		});

		it('Keeps the curatable fields, Internal and Obsolete', async () => {
			await renderWithClient(<AlleleFormHarness mode="create" />);

			expect(heading('Taxon')).toBeInTheDocument();
			expect(heading('Internal')).toBeInTheDocument();
			expect(heading('Obsolete')).toBeInTheDocument();
			expect(heading('Synonyms')).toBeInTheDocument();
			expect(heading('Allele Gene Associations')).toBeInTheDocument();
		});

		it("Shows the data provider the curator's affiliation will assign", async () => {
			localStorage.setItem(
				'cognito-token-storage',
				JSON.stringify({ accessToken: { payload: { 'cognito:groups': ['WBStaff'] } } })
			);

			await renderWithClient(<AlleleFormHarness mode="create" />);

			expect(heading('Data Provider')).toBeInTheDocument();
			expect(screen.getAllByText('WB').length).toBeGreaterThan(0);
		});

		it("Falls back to 'Alliance' when the curator has no MOD group", async () => {
			localStorage.removeItem('cognito-token-storage');

			await renderWithClient(<AlleleFormHarness mode="create" />);

			expect(screen.getAllByText('Alliance').length).toBeGreaterThan(0);
		});
	});

	it('Hides a section isVisible rejects, in either mode', async () => {
		const hideSynonyms = (field) => field !== 'Synonyms';
		const { unmount } = await renderWithClient(
			<AlleleFormHarnessWithVisibility mode="detail" isVisible={hideSynonyms} />
		);

		expect(heading('Synonyms')).not.toBeInTheDocument();
		expect(heading('Symbol')).toBeInTheDocument();
		unmount();

		await renderWithClient(<AlleleFormHarnessWithVisibility mode="create" isVisible={hideSynonyms} />);

		expect(heading('Synonyms')).not.toBeInTheDocument();
		expect(heading('Symbol')).toBeInTheDocument();
	});

	it('Lists every toggleable field the detail page can render', () => {
		// Guards against a section being added to the form without being made hideable.
		for (const field of ['Curie', 'Primary External ID', 'MOD Internal ID', 'Symbol', 'Taxon']) {
			expect(ALLELE_DETAIL_TOGGLEABLE_FIELDS).toContain(field);
		}
		expect(ALLELE_DETAIL_TOGGLEABLE_FIELDS).toContain('Allele Gene Associations');
	});

	it('Offers the create page only the fields create mode renders', () => {
		for (const field of [
			'Curie',
			'Primary External ID',
			'MOD Internal ID',
			'Updated By',
			'Date Updated',
			'Created By',
			'Date Created',
		]) {
			expect(ALLELE_DETAIL_TOGGLEABLE_FIELDS).toContain(field);
			expect(ALLELE_CREATE_TOGGLEABLE_FIELDS).not.toContain(field);
		}
		expect(ALLELE_CREATE_TOGGLEABLE_FIELDS).toContain('Allele Gene Associations');
		expect(ALLELE_CREATE_TOGGLEABLE_FIELDS).toContain('Data Provider');
	});

	it('Does not let the create page hide a required field', () => {
		for (const field of ['Symbol', 'Taxon']) {
			// hideable while editing an existing allele, but not while creating one
			expect(ALLELE_DETAIL_TOGGLEABLE_FIELDS).toContain(field);
			expect(ALLELE_CREATE_TOGGLEABLE_FIELDS).not.toContain(field);
		}
	});

	it('Does not submit the form when Enter is pressed in a field', async () => {
		const { container } = await renderWithClient(<AlleleFormHarness mode="create" />);

		const input = container.querySelector('form input');
		expect(input).not.toBeNull();
		expect(fireEvent.keyDown(input, { key: 'Enter' })).toBe(false);
	});
});

const AlleleFormHarnessWithoutMode = () => {
	const { alleleState, alleleDispatch } = useAlleleReducer();
	const { subResources } = useAlleleSubResources();
	return (
		<SubResourcesProvider value={subResources}>
			<AlleleForm state={alleleState} dispatch={alleleDispatch} isVisible={alwaysVisible} />
		</SubResourcesProvider>
	);
};

const AlleleFormHarnessWithVisibility = ({ mode, isVisible }) => {
	const { alleleState, alleleDispatch } = useAlleleReducer();
	const { subResources } = useAlleleSubResources();
	return (
		<SubResourcesProvider value={subResources}>
			<AlleleForm state={alleleState} dispatch={alleleDispatch} isVisible={isVisible} mode={mode} />
		</SubResourcesProvider>
	);
};
