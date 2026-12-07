import { render } from '@testing-library/react';
import { EditorTooltip } from '../EditorTooltip';
import '../../../../tools/jest/setupTests';

vi.mock('primereact/tooltip', () => ({ Tooltip: ({ children }) => <div>{children}</div> }));

describe('EditorTooltip', () => {
	it('shows a "<" in a value that is not part of a formatting tag, and the text after it', () => {
		const hoverItem = {
			primaryExternalId: 'MGI:7626289',
			alleleFullName: { displayText: 'Gramd1b<tm1.1Pton full name' },
			alleleSynonyms: [{ displayText: 'Heal28<SM/J' }],
		};

		const result = render(<EditorTooltip op={null} autocompleteHoverItem={hoverItem} />);

		expect(result.getByText('Name:', { exact: false })).toHaveTextContent('Name: Gramd1b<tm1.1Pton full name');
		expect(result.getByText('Synonym:', { exact: false })).toHaveTextContent('Synonym: Heal28<SM/J');
	});

	it('shows markup in a value other than formatting tags as text, and keeps formatting tags', () => {
		const hoverItem = { name: 'Foo<img src=x>', symbol: 'Pax6<sup>Sey</sup>' };

		const { container } = render(<EditorTooltip op={null} autocompleteHoverItem={hoverItem} />);

		expect(container.querySelector('img')).toBeNull();
		expect(container.querySelector('sup')).toHaveTextContent('Sey');
	});

	it('keeps the unique ID out of a formatting tag the condition summary leaves open', () => {
		const hoverItem = { conditionSummary: 'heat<sup>37', uniqueId: 'ZECO:1' };

		const { container } = render(<EditorTooltip op={null} autocompleteHoverItem={hoverItem} />);

		expect(container.querySelector('sup')).toHaveTextContent(/^37$/);
		expect(container).toHaveTextContent('Condition: heat37 (ZECO:1)');
	});
});
