import React from 'react';
import { onSelectionOver } from '../../../../../utils/utils';
import { FormattingHtml } from '../../../../FormattingHtml';

export const ExConAutocompleteTemplate = ({ item, setAutocompleteHoverItem, op, query }) => {
	return (
		<div>
			<FormattingHtml
				onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
				html={item.conditionSummary}
			/>
		</div>
	);
};
