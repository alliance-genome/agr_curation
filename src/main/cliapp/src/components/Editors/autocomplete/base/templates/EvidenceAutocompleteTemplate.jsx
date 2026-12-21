import React from 'react';
import { labelWithIdentifier, onSelectionOver } from '../../../../../utils/utils';
import { FormattingHtml } from '../../../../FormattingHtml';

export const EvidenceAutocompleteTemplate = ({ item, setAutocompleteHoverItem, op, query }) => {
	return (
		<div>
			<FormattingHtml
				onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
				html={labelWithIdentifier(`${item.abbreviation} - ${item.name}`, item.curie)}
			/>
		</div>
	);
};
