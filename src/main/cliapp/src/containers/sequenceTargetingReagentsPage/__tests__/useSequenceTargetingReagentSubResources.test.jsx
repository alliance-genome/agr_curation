import { act, renderHook, waitFor } from '@testing-library/react';
import { useSequenceTargetingReagentSubResources } from '../useSequenceTargetingReagentSubResources';

vi.mock('../../../service/SequenceTargetingReagentSubResourceService', async () =>
	(await import('./strDetailTestUtils')).mockStrSubResourceService({ replaceRows: vi.fn() })
);

describe('useSequenceTargetingReagentSubResources carryOverAll', () => {
	it('copies the rows of shown lists and starts hidden ones empty', async () => {
		const { result } = renderHook(() => useSequenceTargetingReagentSubResources());

		act(() => {
			result.current.subResources.synonyms.setRows([{ synonym: 'pax6b-MO9', dataKey: 'a' }]);
			result.current.subResources.references.setRows([{ curie: 'PMID:1', dataKey: 'r' }]);
		});
		await waitFor(() => expect(result.current.subResources.references.rows).toHaveLength(1));

		await act(() => result.current.carryOverAll((field) => field !== 'References'));

		expect(result.current.subResources.references.rows).toEqual([]);
		expect(result.current.subResources.synonyms.rows).toEqual([expect.objectContaining({ synonym: 'pax6b-MO9' })]);
		expect(result.current.subResources.synonyms.rows[0].dataKey).not.toEqual('a');
		expect(result.current.subResources.synonyms.isDirty).toBe(true);
	});
});
