import { plainStringList } from '../plainStringLists';

const list = plainStringList({ path: 'synonyms', label: 'synonyms', errorField: 'synonyms', rowField: 'synonym' });

describe('plainStringList', () => {
	it('holds each string as a row of its own, with its own dataKey', () => {
		const rows = list.prepare(['MO1-pax6', 'pax6a-MO1']);

		expect(rows.map((row) => row.synonym)).toEqual(['MO1-pax6', 'pax6a-MO1']);
		expect(new Set(rows.map((row) => row.dataKey)).size).toBe(2);
		expect(list.prepare(undefined)).toEqual([]);
	});

	it('sends each row as its string', () => {
		expect(list.prepare(['MO1-pax6']).map(list.strip)).toEqual(['MO1-pax6']);
	});

	it('compares lists by their strings, row by row, reading a blank row as empty', () => {
		const rows = list.prepare(['a', 'b']);

		expect(list.isSame(rows, list.prepare(['a', 'b']))).toBe(true);
		expect(list.isSame(rows, list.prepare(['b', 'a']))).toBe(false);
		expect(list.isSame(list.prepare([undefined]), list.prepare(['']))).toBe(true);
	});

	it('copies the strings of rows held as the API returns them or as the table holds them', () => {
		expect(list.buildCopies(['a']).map((row) => row.synonym)).toEqual(['a']);
		expect(list.buildCopies(list.prepare(['b'])).map((row) => row.synonym)).toEqual(['b']);
	});
});
