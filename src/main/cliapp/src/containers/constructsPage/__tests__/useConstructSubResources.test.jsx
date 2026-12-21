import { act, renderHook, waitFor } from '@testing-library/react';
import { useConstructSubResources } from '../useConstructSubResources';

vi.mock('../../../service/ConstructSubResourceService', async () =>
	(await import('./constructServiceMocks')).mockConstructSubResourceService()
);

describe('useConstructSubResources carryOverAll', () => {
	it('copies the rows of shown lists and starts hidden ones empty', async () => {
		const { result } = renderHook(() => useConstructSubResources());

		act(() => {
			result.current.subResources.secondaryIdentifiers.setRows([{ secondaryId: 'A', dataKey: 'a' }]);
			result.current.subResources.references.setRows([{ curie: 'PMID:1', dataKey: 'r' }]);
		});
		await waitFor(() => expect(result.current.subResources.references.rows).toHaveLength(1));

		act(() => result.current.carryOverAll((field) => field !== 'References'));

		await waitFor(() => expect(result.current.subResources.references.rows).toEqual([]));
		expect(result.current.subResources.secondaryIdentifiers.rows).toEqual([
			expect.objectContaining({ secondaryId: 'A' }),
		]);
		expect(result.current.subResources.secondaryIdentifiers.rows[0].dataKey).not.toEqual('a');
		expect(result.current.subResources.secondaryIdentifiers.isDirty).toBe(true);
	});
});
