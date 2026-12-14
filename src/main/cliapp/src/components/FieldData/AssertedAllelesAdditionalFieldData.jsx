import React from 'react';
import { getIdentifier } from '../../utils/utils';
import { FormattingHtml } from '../FormattingHtml';

export function AssertedAllelesAdditionalFieldData({ fieldData }) {
	let ret = [];
	if (fieldData && fieldData.length > 0) {
		for (let i = 0; i < fieldData.length; i++) {
			if (getIdentifier(fieldData[i]) !== '' && fieldData[i]['type'] === 'Allele') {
				ret.push(<FormattingHtml key={i} className="p-info" html={fieldData[i]['alleleSymbol']['displayText']} />);
			}
		}
	}
	return ret;
}
