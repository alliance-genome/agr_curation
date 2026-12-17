import { useQuery } from '@tanstack/react-query';
import { useEffect } from 'react';
import { errorMessageOf } from '../utils/utils';

/**
 * Loads one page of a table's search results and hands them to the table. When the search fails it
 * empties the table and shows the server's error message in a sticky toast, replacing any earlier one.
 *
 * @param {Object} options
 * @param {Object} options.tableState - the table's rows, page, sort and filters
 * @param {string} options.endpoint - the entity endpoint to search
 * @param {Object} [options.sortMapping] - sort fields to send in place of a column's own field
 * @param {string[]} [options.nonNullFieldsTable] - fields every result must have
 * @param {Object} [options.fixedFilters] - filters sent with every search but not shown in the table
 * @param {Function} options.setIsInEditMode - sets whether the table is being edited
 * @param {Function} options.setEntities - sets the rows shown in the table
 * @param {Function} options.setTotalRecords - sets the total number of matching records
 * @param {Object} options.toast_topleft - ref to the toast that shows search errors
 * @param {Object} options.searchService - the service that runs the search
 * @returns {{ data: Object, isSuccess: boolean, isError: boolean, isPending: boolean, isFetching: boolean, isLoading: boolean }} the query's results and state
 */
export const useGetTableData = ({
	tableState,
	endpoint,
	sortMapping,
	nonNullFieldsTable,
	fixedFilters,
	setIsInEditMode,
	setEntities,
	setTotalRecords,
	toast_topleft,
	searchService,
}) => {
	// fixedFilters are sent with every search but are not part of the table state, so the user can
	// neither see nor remove them: e.g. a table restricted to the cassettes of one construct.
	const filters = fixedFilters ? { ...tableState.filters, ...fixedFilters } : tableState.filters;

	const { data, error, isSuccess, isError, isPending, isFetching, isLoading } = useQuery({
		queryKey: [tableState.tableKeyName, tableState.rows, tableState.page, tableState.multiSortMeta, filters],

		queryFn: () =>
			searchService.search(
				endpoint,
				tableState.rows,
				tableState.page,
				tableState.multiSortMeta,
				filters,
				sortMapping,
				[],
				nonNullFieldsTable
			),
		placeholderData: (previousData) => previousData,
		refetchOnWindowFocus: false,
		enabled: !!tableState.rows,
	});

	useEffect(() => {
		if (!isError || !error) return;
		setEntities([]);
		setTotalRecords(0);
		toast_topleft?.current?.replace({
			severity: 'error',
			summary: 'Search error',
			detail: errorMessageOf(error),
			sticky: true,
		});
	}, [error, isError, setEntities, setTotalRecords, toast_topleft]);

	// Handle query success in useEffect (v5 removed onSuccess from useQuery)
	useEffect(() => {
		if (isSuccess && data) {
			setIsInEditMode(false);
			setEntities(data.results);
			setTotalRecords(data.totalResults);
		}
	}, [data, setIsInEditMode, setEntities, setTotalRecords, isSuccess]);

	return { data, isSuccess, isError, isPending, isFetching, isLoading };
};
