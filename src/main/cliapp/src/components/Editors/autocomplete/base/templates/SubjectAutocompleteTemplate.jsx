import React from 'react';
import { onSelectionOver, getIdentifier, labelWithIdentifier } from '../../../../../utils/utils';
import { FormattingHtml } from '../../../../FormattingHtml';

export const SubjectAutocompleteTemplate = ({ item, setAutocompleteHoverItem, op, query }) => {
	if (item.geneSymbol) {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={labelWithIdentifier(item.geneSymbol.displayText, getIdentifier(item))}
				/>
			</div>
		);
	} else if (item.agmSymbol) {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={labelWithIdentifier(item.agmSymbol.displayText, getIdentifier(item))}
				/>
			</div>
		);
	} else if (item.alleleSymbol) {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={labelWithIdentifier(item.alleleSymbol.displayText, getIdentifier(item))}
				/>
			</div>
		);
	} else if (item.geneFullName) {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={labelWithIdentifier(item.geneFullName.displayText, getIdentifier(item))}
				/>
			</div>
		);
	} else if (item.alleleFullName) {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={labelWithIdentifier(item.alleleFullName.displayText, getIdentifier(item))}
				/>
			</div>
		);
	} else if (item.agmFullName) {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={labelWithIdentifier(item.agmFullName.displayText, getIdentifier(item))}
				/>
			</div>
		);
	} else {
		return (
			<div>
				<FormattingHtml
					onMouseOver={(event) => onSelectionOver(event, item, query, op, setAutocompleteHoverItem)}
					html={getIdentifier(item)}
				/>
			</div>
		);
	}
};
