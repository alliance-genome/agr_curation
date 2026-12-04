import '@testing-library/jest-dom';
import { server } from './server.js';

if (typeof structuredClone === 'undefined') {
	global.structuredClone = (val) => JSON.parse(JSON.stringify(val));
}

// jsdom reports every style sheet it cannot parse, with the whole sheet attached, and it cannot parse the `@layer`
// blocks PrimeReact injects. Those reports are dropped; every other jsdom error is printed as jsdom prints it.
const { virtualConsole } = globalThis.jsdom;
const reportJsdomError = virtualConsole.listeners('jsdomError');
virtualConsole.removeAllListeners('jsdomError');
virtualConsole.on('jsdomError', (error) => {
	if (error.type !== 'css parsing') reportJsdomError.forEach((report) => report(error));
});

const localStorageMock = (function () {
	let store = {};

	return {
		getItem(key) {
			return store[key] || null;
		},

		setItem(key, value) {
			store[key] = value;
		},

		clear() {
			store = {};
		},

		removeItem(key) {
			delete store[key];
		},

		getAll() {
			return store;
		},
	};
})();

Object.defineProperty(global, 'localStorage', { value: localStorageMock });
let uuidCount = 0;

Object.defineProperty(global.window, 'crypto', {
	value: {
		// Unique per call, as the real implementation is: rows are keyed by it, so a repeated
		// value collapses every row of a table onto one key.
		randomUUID: vi.fn(() => `mock-uuid-${++uuidCount}`),
	},
});

export const setLocalStorage = (id, data) => {
	window.localStorage.setItem(id, JSON.stringify(data));
};

const mockOktaTokenStorage = {
	accessToken: {
		tokenType: 'test type',
		accessToken: 'test access token',
	},
};
let mockConsoleError;
let mockConsoleWarn;
// Establish API and local storage mocking before all tests.
beforeAll(() => {
	server.listen({
		onUnhandledRequest: 'bypass',
	});
	window.localStorage.clear();
	setLocalStorage('okta-token-storage', mockOktaTokenStorage);
});

beforeEach(() => {
	mockConsoleError = vi.spyOn(console, 'error');
	mockConsoleWarn = vi.spyOn(console, 'warn');
	mockConsoleError.mockImplementation(() => {});
	mockConsoleWarn.mockImplementation(() => {});
});

// Reset any request handlers that we may add during the tests,
// so they don't affect other tests.
afterEach(() => {
	mockConsoleError.mockRestore();
	mockConsoleWarn.mockRestore();
	server.resetHandlers();
});

// Clean up after the tests are finished.
afterAll(() => server.close());
