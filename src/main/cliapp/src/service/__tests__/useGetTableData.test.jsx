import { renderHook, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useGetTableData } from '../useGetTableData';

const renderTableData = (search) => {
	const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
	const wrapper = ({ children }) => <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
	const replace = vi.fn();
	const setEntities = vi.fn();
	const setTotalRecords = vi.fn();
	renderHook(
		() =>
			useGetTableData({
				tableState: { tableKeyName: 'test', rows: 10, page: 0, multiSortMeta: [], filters: {} },
				endpoint: 'phenotype-annotation',
				setIsInEditMode: vi.fn(),
				setEntities,
				setTotalRecords,
				toast_topleft: { current: { replace } },
				searchService: { search },
			}),
		{ wrapper }
	);
	return { replace, setEntities, setTotalRecords };
};

describe('useGetTableData', () => {
	it('Shows the server error message when the search fails', async () => {
		const search = vi.fn().mockRejectedValue({
			message: 'Request failed with status code 400',
			response: { data: { errorMessage: "SearchException: HSEARCH000610: Unknown field 'crossReferences.foo'." } },
		});

		const { replace, setEntities, setTotalRecords } = renderTableData(search);

		await waitFor(() => expect(replace).toHaveBeenCalledTimes(1));
		expect(setEntities).toHaveBeenCalledWith([]);
		expect(setTotalRecords).toHaveBeenCalledWith(0);
		expect(replace).toHaveBeenCalledWith(
			expect.objectContaining({
				severity: 'error',
				detail: "SearchException: HSEARCH000610: Unknown field 'crossReferences.foo'.",
				sticky: true,
			})
		);
	});

	it('Falls back to the request error message when the server sends none', async () => {
		const search = vi.fn().mockRejectedValue({ message: 'Network Error' });

		const { replace } = renderTableData(search);

		await waitFor(() => expect(replace).toHaveBeenCalledWith(expect.objectContaining({ detail: 'Network Error' })));
	});

	it('Hands the results to the table when the search succeeds', async () => {
		const search = vi.fn().mockResolvedValue({ results: [{ id: 1 }], totalResults: 1 });

		const { replace, setEntities, setTotalRecords } = renderTableData(search);

		await waitFor(() => expect(setEntities).toHaveBeenCalledWith([{ id: 1 }]));
		expect(setTotalRecords).toHaveBeenCalledWith(1);
		expect(replace).not.toHaveBeenCalled();
	});
});
