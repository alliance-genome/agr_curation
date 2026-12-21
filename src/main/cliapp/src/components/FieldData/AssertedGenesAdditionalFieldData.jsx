import React from 'react';
import { getIdentifier } from '../../utils/utils';
import { FormattingHtml } from '../FormattingHtml';

export function AssertedGenesAdditionalFieldData({ fieldData }) {
	let ret = [];
	if (fieldData && fieldData.length > 0) {
		for (let i = 0; i < fieldData.length; i++) {
			if (getIdentifier(fieldData[i]) !== '' && fieldData[i]['type'] === 'Gene')
				ret.push(<FormattingHtml key={i} className="p-info" html={fieldData[i]['geneSymbol']['displayText']} />);
		}
	}
	return ret;
}
