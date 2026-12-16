import { Endpoints } from '../../../../constants/Endpoints';
import { AUTOCOMPLETE_CONFIGS, getAutocompleteFields } from '../../../../constants/FilterFields';
import { getIdentifier, onSelectionOver } from '../../../../utils/utils';
import { FormattingHtml } from '../../../FormattingHtml';

/**
 * An STR's name and identifier, e.g. "morpholino-1 (ZFIN:ZDB-MRPHLNO-1)"; the identifier alone when the STR has no
 * name, or a name equal to it.
 *
 * @param {Object} str a sequence targeting reagent
 * @returns {string} the label
 */
export const strSuggestionLabel = (str) => {
	const identifier = getIdentifier(str) || '';
	return str?.name && str.name !== identifier ? `${str.name} (${identifier})` : identifier;
};

/**
 * The STR autosuggest: searches an STR's curie, primary external ID, MOD internal ID, name and synonyms, and shows each
 * suggestion by its name and identifier. Hovering a suggestion shows its details in the editor tooltip.
 */
export const strSearchConfig = {
	endpoint: Endpoints.Entity.SEQUENCE_TARGETING_REAGENT,
	autocompleteFields: getAutocompleteFields(AUTOCOMPLETE_CONFIGS.sequenceTargetingReagentAutocompleteConfig),
	filterName: 'sequenceTargetingReagentFilter',
	valueDisplay: (item, setAutocompleteHoverItem, op, query) => (
		<div>
			<FormattingHtml
				onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
				html={strSuggestionLabel(item)}
			/>
		</div>
	),
};
