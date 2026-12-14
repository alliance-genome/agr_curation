import { act, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { DataLoadsComponent } from '../DataLoadsComponent';

const find = vi.hoisted(() => vi.fn());
vi.mock('../../../hooks/useAuth', () => ({ useAuth: () => ({ authState: {} }) }));
vi.mock('../../../service/SiteQueryHooks', () => ({ useApiVersion: () => ({ data: {} }) }));
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		find = find;
	},
}));

afterEach(() => vi.unstubAllGlobals());

it.each(['CLOSING', 'CLOSED'])('reuses a live socket, replaces a %s socket and closes on unmount', async (state) => {
	const user = userEvent.setup();
	const sockets = [];
	class MockWebSocket {
		static CONNECTING = 0;
		static OPEN = 1;
		static CLOSING = 2;
		static CLOSED = 3;
		readyState = MockWebSocket.OPEN;
		constructor() {
			sockets.push(this);
		}
		close() {
			this.readyState = MockWebSocket.CLOSED;
		}
	}
	vi.stubGlobal('WebSocket', MockWebSocket);
	find
		.mockResolvedValueOnce({ results: [{ id: 1, name: 'First group' }] })
		.mockResolvedValueOnce({ results: [{ id: 1, name: 'Updated group' }] })
		.mockResolvedValueOnce({ results: [{ id: 1, name: 'Another update' }] });

	const { unmount } = renderWithClient(<DataLoadsComponent />);
	await screen.findByText('First group');
	expect(sockets).toHaveLength(1);

	const refresh = screen.getByRole('button', { name: 'Refresh Data' });
	await user.click(refresh);
	await screen.findByText('Updated group');
	expect(sockets).toHaveLength(1);
	expect(sockets[0].readyState).toBe(MockWebSocket.OPEN);
	act(() => sockets[0].onmessage({ data: JSON.stringify({ message: 'Gene load', currentCount: 1, totalSize: 2 }) }));
	expect(screen.getByText('Gene load')).toBeInTheDocument();

	sockets[0].readyState = MockWebSocket[state];
	await user.click(refresh);
	await screen.findByText('Another update');
	expect(sockets).toHaveLength(2);
	expect(sockets[0].onmessage).toBeNull();

	unmount();
	expect(sockets[1].readyState).toBe(MockWebSocket.CLOSED);
});
