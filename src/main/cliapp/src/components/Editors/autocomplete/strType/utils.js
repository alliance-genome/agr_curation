import { buildSearchFn } from '../base/buildSearchFn';
import { Endpoints } from '../../../../constants/Endpoints';
import { AUTOCOMPLETE_CONFIGS, getAutocompleteFields } from '../../../../constants/FilterFields';

/** The SO term search of a sequence targeting reagent's STR Type. */
export const strTypeSearchConfig = {
	endpoint: Endpoints.Ontology.SO,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.ontologyTermAutocompleteConfig),
	filterName: 'strTypeFilter',
};

/** Searches the SO terms an STR Type field suggests. */
export const strTypeSearch = buildSearchFn(strTypeSearchConfig);
