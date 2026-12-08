import React from 'react';
import { onSelectionOver } from '../../../../../utils/utils';
import { FormattingHtml } from '../../../../FormattingHtml';

export const VocabTermAutocompleteTemplate = ({ item, setAutocompleteSelectedItem, op, query }) => {
	return (
		<div>
			<FormattingHtml
				onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteSelectedItem)}
				html={item.name}
			/>
		</div>
	);
};
