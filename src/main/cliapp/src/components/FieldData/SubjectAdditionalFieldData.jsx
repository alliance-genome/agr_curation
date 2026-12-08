import React from 'react';
import { getIdentifier, sanitizeFormattingHtml } from '../../utils/utils';
import { FormattingHtml } from '../FormattingHtml';

export function SubjectAdditionalFieldData({ fieldData }) {
	if (fieldData && getIdentifier(fieldData) !== '') {
		if (fieldData['type'] === 'Gene')
			return (
				<FormattingHtml
					className="p-info"
					html={`${sanitizeFormattingHtml(fieldData['geneSymbol']['displayText'])}(Gene)`}
				/>
			);
		else if (fieldData['type'] === 'Allele')
			return (
				<FormattingHtml
					className="p-info"
					html={`${sanitizeFormattingHtml(fieldData['alleleSymbol']['displayText'])}(Allele)`}
				/>
			);
		else if (fieldData['type'] === 'AffectedGenomicModel') {
			let name = fieldData.agmFullName ? fieldData.agmFullName.displayText : getIdentifier(fieldData);
			return <FormattingHtml className="p-info" html={`${sanitizeFormattingHtml(name)}(AGM)`} />;
		}
	}
	return null;
}
