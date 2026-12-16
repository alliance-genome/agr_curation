import { useEffect, useState } from 'react';
import { InputText } from 'primereact/inputtext';

export function FilterComponentInputText({ isInEditMode, filterConfig, currentFilters, onFilter }) {
	const fieldSet = filterConfig.fieldSets[0];

	const [filterValue, setFilterValue] = useState(
		currentFilters && currentFilters[fieldSet.filterName]
			? currentFilters[fieldSet.filterName][fieldSet.fields[0]].queryString
			: ''
	);

	useEffect(() => {
		if (currentFilters && currentFilters[fieldSet.filterName]) {
			const existingFilter = currentFilters[fieldSet.filterName];
			const queryString = existingFilter[fieldSet.fields[0]]?.queryString;
			setFilterValue(queryString || '');
			// If saved filter's fields differ from the fieldSet (e.g. fieldSet was expanded or trimmed), re-apply with the current fields
			const savedFields = Object.keys(existingFilter).filter((f) => f !== 'nonNullFields' && f !== 'nullFields');
			if (
				queryString &&
				(fieldSet.fields.some((f) => !existingFilter[f]) || savedFields.some((f) => !fieldSet.fields.includes(f)))
			) {
				const newFilter = {};
				fieldSet.fields.forEach((key) => {
					newFilter[key] = { queryString, tokenOperator: 'AND' };
				});
				onFilter({ ...currentFilters, [fieldSet.filterName]: newFilter });
			}
		} else {
			setFilterValue('');
		}
		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [currentFilters, fieldSet]);

	return (
		<InputText
			disabled={isInEditMode}
			value={filterValue}
			onChange={(e) => {
				setFilterValue(e.target.value);
				let filter = {};
				if (e.target.value.length !== 0) {
					fieldSet.fields.forEach((key) => {
						filter[key] = {
							queryString: e.target.value,
							tokenOperator: 'AND',
							// add filterConfig.useKeywords
						};
					});
					if (filterConfig.nonNullFields) {
						filter['nonNullFields'] = filterConfig.nonNullFields.fields;
					}
					if (filterConfig.nullFields) {
						filter['nullFields'] = filterConfig.nullFields.fields;
					}
				} else {
					filter = null;
				}

				const filtersCopy = currentFilters ? currentFilters : {};
				if (filter === null) {
					delete filtersCopy[fieldSet.filterName];
				} else {
					filtersCopy[fieldSet.filterName] = filter;
				}
				onFilter(filtersCopy);
			}}
		/>
	);
}
