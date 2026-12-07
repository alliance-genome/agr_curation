import React from 'react';
import { getIdentifier } from '../../utils/utils';
import { FormattingHtml } from '../FormattingHtml';

export function GeneticModifierAgmsAdditionalFieldData({ fieldData }) {
	let ret = [];
	if (fieldData && fieldData.length > 0) {
		for (let i = 0; i < fieldData.length; i++) {
			if (getIdentifier(fieldData[i]) !== '') {
				ret.push(<FormattingHtml key={i} className="p-info" html={fieldData[i]['name']} />);
			}
		}
	}
	return ret;
}
