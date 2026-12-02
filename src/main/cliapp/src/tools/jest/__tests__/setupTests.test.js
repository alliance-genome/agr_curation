// jsdom's own reporter writes through the console it was created with, so these tests watch stderr.
describe('jsdom errors in test output', () => {
	afterEach(() => {
		vi.restoreAllMocks();
		document.head.innerHTML = '';
	});

	it('leaves out a style sheet jsdom cannot parse', () => {
		const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
		const stderrWrite = vi.spyOn(process.stderr, 'write').mockImplementation(() => true);
		const style = document.createElement('style');
		style.textContent = '@layer primereact { .p-button { color: red; } }';

		document.head.appendChild(style);

		expect(consoleError).not.toHaveBeenCalled();
		expect(stderrWrite).not.toHaveBeenCalled();
	});

	it('prints any other jsdom error with its detail', () => {
		const stderrWrite = vi.spyOn(process.stderr, 'write').mockImplementation(() => true);
		const error = new Error('Uncaught in a script');
		error.type = 'unhandled exception';
		error.detail = 'the thrown value';

		globalThis.jsdom.virtualConsole.emit('jsdomError', error);

		const printed = stderrWrite.mock.calls.map(([text]) => String(text)).join('');
		expect(printed).toContain('Uncaught in a script');
		expect(printed).toContain('the thrown value');
	});
});
