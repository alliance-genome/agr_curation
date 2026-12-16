import { render } from '@testing-library/react';
import { FilterComponentInputText } from '../FilterComponentInputText';

const filterConfig = {
	filterComponentType: 'input',
	fieldSets: [{ filterName: 'crossReferenceFilter', fields: ['crossReference.displayName'] }],
};

const savedFilter = (fields) => ({
	crossReferenceFilter: Object.fromEntries(fields.map((f) => [f, { queryString: 'MIM:6127', tokenOperator: 'AND' }])),
});

describe('FilterComponentInputText', () => {
	it('Re-applies a saved filter that still carries fields dropped from the fieldSet', () => {
		const onFilter = vi.fn();

		render(
			<FilterComponentInputText
				filterConfig={filterConfig}
				currentFilters={savedFilter([
					'crossReference.displayName',
					'crossReferences.resourceDescriptorPage.name',
					'crossReferences.referencedCurie',
				])}
				onFilter={onFilter}
			/>
		);

		expect(onFilter).toHaveBeenCalledWith({
			crossReferenceFilter: { 'crossReference.displayName': { queryString: 'MIM:6127', tokenOperator: 'AND' } },
		});
	});

	it('Leaves a saved filter alone when its fields match the fieldSet', () => {
		const onFilter = vi.fn();

		render(
			<FilterComponentInputText
				filterConfig={filterConfig}
				currentFilters={savedFilter(['crossReference.displayName'])}
				onFilter={onFilter}
			/>
		);

		expect(onFilter).not.toHaveBeenCalled();
	});
});
