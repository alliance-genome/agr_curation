import { renderHook, act } from '@testing-library/react';
import { useAGMReducer } from '../useAGMReducer';

describe('useAGMReducer', () => {
	describe('SET', () => {
		const storedAgm = {
			agmFullName: { displayText: 'wild isolate 1' },
		};

		it('Shows the sections of the objects the AGM holds', () => {
			const { result } = renderHook(() => useAGMReducer());

			act(() => result.current.agmDispatch({ type: 'SET', value: storedAgm }));

			const { entityStates, agm } = result.current.agmState;
			expect(entityStates.agmFullName.show).toBe(true);
			expect(entityStates.agmFullName.editingRows).toEqual({ [agm.agmFullName.dataKey]: true });
		});

		it('Closes the sections of the objects a later AGM lacks', () => {
			const { result } = renderHook(() => useAGMReducer());
			act(() => result.current.agmDispatch({ type: 'SET', value: storedAgm }));

			act(() => result.current.agmDispatch({ type: 'SET', value: { taxon: { curie: 'NCBITaxon:6239' } } }));

			const { entityStates } = result.current.agmState;
			expect(entityStates.agmFullName.show).toBe(false);
			expect(entityStates.agmFullName.editingRows).toEqual({});
		});
	});
});
