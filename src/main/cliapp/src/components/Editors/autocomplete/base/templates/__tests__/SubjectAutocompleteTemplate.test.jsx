import { render } from '@testing-library/react';
import { SubjectAutocompleteTemplate } from '../SubjectAutocompleteTemplate';
import '../../../../../../tools/jest/setupTests';

describe('SubjectAutocompleteTemplate', () => {
	it('shows a "<" that is not part of a formatting tag, and the identifier after it', () => {
		const item = { alleleSymbol: { displayText: 'Gramd1b<tm1.1Pton' }, primaryExternalId: 'MGI:7626289' };

		const result = render(<SubjectAutocompleteTemplate item={item} />);

		expect(result.getByText('Gramd1b<tm1.1Pton (MGI:7626289)')).toBeInTheDocument();
	});

	it('shows markup other than formatting tags as text', () => {
		const item = { geneSymbol: { displayText: 'Foo<img src=x>' }, primaryExternalId: 'MGI:1' };

		const { container } = render(<SubjectAutocompleteTemplate item={item} />);

		expect(container.querySelector('img')).toBeNull();
	});

	it('keeps the identifier out of a formatting tag the symbol leaves open', () => {
		const item = { alleleSymbol: { displayText: 'Pax6<sup>Sey' }, primaryExternalId: 'MGI:1' };

		const { container } = render(<SubjectAutocompleteTemplate item={item} />);

		expect(container.querySelector('sup')).toHaveTextContent(/^Sey$/);
	});
});
