import { renderHook } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { useDetailIdentifier } from '../useDetailIdentifier';

const identifierAt = (entry) => {
	const wrapper = ({ children }) => (
		<MemoryRouter initialEntries={[entry]}>
			<Routes>
				<Route path="/gene/:identifier" element={children} />
			</Routes>
		</MemoryRouter>
	);
	return renderHook(() => useDetailIdentifier(), { wrapper }).result.current;
};

describe('useDetailIdentifier', () => {
	it('Reads the identifier from the route', () => {
		expect(identifierAt('/gene/AGRKB:105000001495029')).toEqual('AGRKB:105000001495029');
	});

	it('Decodes an encoded identifier', () => {
		expect(identifierAt('/gene/WB:WBsf%23Cjap.Contig6%23376%23%2B%23SL2')).toEqual('WB:WBsf#Cjap.Contig6#376#+#SL2');
	});

	it('Joins back the part of a pasted identifier the router split off at a raw #', () => {
		expect(identifierAt('/gene/WB:WBsf#Cjap.Contig6#376#+#SL2')).toEqual('WB:WBsf#Cjap.Contig6#376#+#SL2');
	});

	it('Decodes the split-off part as the router decodes the path', () => {
		expect(identifierAt('/gene/MGI:a#b%20c')).toEqual('MGI:a#b c');
	});

	it('Keeps the split-off part as typed when it is not valid percent-encoding', () => {
		expect(identifierAt('/gene/MGI:a#b%zz')).toEqual('MGI:a#b%zz');
	});
});
