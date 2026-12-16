import { useQuery } from '@tanstack/react-query';
import { useEffect } from 'react';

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
			detail: error.response?.data?.errorMessage ?? error.message,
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
