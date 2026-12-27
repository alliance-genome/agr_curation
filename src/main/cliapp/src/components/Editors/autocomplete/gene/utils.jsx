import { buildSearchFn } from '../base/buildSearchFn';
import { buildCuratorSpeciesFilter, getIdentifier } from '../../../../utils/utils';
import { Endpoints } from '../../../../constants/Endpoints';
import { SubjectAutocompleteTemplate } from '../base/templates/SubjectAutocompleteTemplate';
import { AUTOCOMPLETE_CONFIGS, getAutocompleteFields } from '../../../../constants/FilterFields';

const geneValueDisplay = (item, setAutocompleteHoverItem, op, query) => (
	<SubjectAutocompleteTemplate item={item} setAutocompleteHoverItem={setAutocompleteHoverItem} op={op} query={query} />
);

export const withSearchConfig = {
	endpoint: Endpoints.Entity.GENE,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.geneAutocompleteConfig),
	filterName: 'withFilter',
	otherFilters: { taxonFilter: { 'taxon.curie': { queryString: 'NCBITaxon:9606' } } },
	valueDisplay: geneValueDisplay,
};

export const assertedGenesSearchConfig = {
	endpoint: Endpoints.Entity.GENE,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.assertedGenesAutocompleteConfig),
	filterName: 'assertedGenesFilter',
	otherFilters: () => buildCuratorSpeciesFilter(),
	valueDisplay: geneValueDisplay,
};

export const alleleGeneObjectSearchConfig = {
	endpoint: Endpoints.Entity.GENE,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.geneAutocompleteConfig),
	filterName: 'objectFilter',
	valueDisplay: geneValueDisplay,
};

export const diseaseGeneticModifierGenesSearchConfig = {
	endpoint: Endpoints.Entity.GENE,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.geneAutocompleteConfig),
	filterName: 'geneticModifierGenesFilter',
	otherFilters: () => buildCuratorSpeciesFilter(),
	valueDisplay: geneValueDisplay,
};

export const withSearch = buildSearchFn(withSearchConfig);
export const assertedGenesSearch = buildSearchFn(assertedGenesSearchConfig);
export const diseaseGeneticModifierGenesSearch = buildSearchFn(diseaseGeneticModifierGenesSearchConfig);

/**
 * A gene's symbol and identifier as plain text, e.g. "pax6a (ZFIN:ZDB-GENE-990415-200)"; the identifier alone when the
 * gene has no symbol, or a symbol equal to it.
 *
 * @param {Object} [gene]
 * @returns {string} the label
 */
export const geneLabel = (gene) => {
	const identifier = getIdentifier(gene) || '';
	const symbol = gene?.geneSymbol?.formatText;
	return symbol && symbol !== identifier ? `${symbol} (${identifier})` : identifier;
};

/** The gene autosuggest of an STR's targeted gene, searching every gene by its symbol, names and identifiers. */
export const targetedGeneSearchConfig = {
	endpoint: Endpoints.Entity.GENE,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.geneAutocompleteConfig),
	filterName: 'targetedGeneFilter',
	valueDisplay: geneValueDisplay,
};
