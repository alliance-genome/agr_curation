import React, { useState } from 'react';
import { screen } from '@testing-library/react';
import { Endpoints } from '../../constants/Endpoints';
import { FILTER_CONFIGS } from '../../constants/FilterFields';
import { renderWithClient } from '../../tools/jest/utils';
import { useMultiSelectAggregationQuery } from '../useMultiSelectAggregationQuery';

function ProviderFilter({ endpoint, filterConfig, searchService }) {
	const [options, setSelectableOptions] = useState([]);
	const [, setSelectedOptions] = useState();
	useMultiSelectAggregationQuery({
		endpoint,
		filterConfig,
		fieldSet: filterConfig.fieldSets[0],
		searchService,
		setSelectableOptions,
		setSelectedOptions,
	});
	return <span>{options.map((option) => option.optionLabel).join(', ')}</span>;
}

const agm = {
	endpoint: Endpoints.Entity.AGM,
	filterConfig: FILTER_CONFIGS.agmDataProviderFilterConfig,
	provider: 'ZFIN',
};
const allele = {
	endpoint: Endpoints.Entity.ALLELE,
	filterConfig: FILTER_CONFIGS.alleleDataProviderFilterConfig,
	provider: 'MGI',
};

it.each([
	['AGM to allele', agm, allele],
	['allele to AGM', allele, agm],
])('keeps provider options separate when navigating from %s', async (_, first, second) => {
	const searchService = {
		search: vi.fn(async (endpoint) => ({
			aggregations: {
				'dataProvider.abbreviation': { [endpoint === agm.endpoint ? agm.provider : allele.provider]: 1 },
			},
		})),
	};
	const filter = (table) => <ProviderFilter key={table.endpoint} {...table} searchService={searchService} />;
	const { rerender } = renderWithClient(filter(first));
	await screen.findByText(first.provider);
	rerender(filter(second));
	await screen.findByText(second.provider);
	rerender(filter(first));
	await screen.findByText(first.provider);
	expect(searchService.search).toHaveBeenCalledTimes(2);
});
