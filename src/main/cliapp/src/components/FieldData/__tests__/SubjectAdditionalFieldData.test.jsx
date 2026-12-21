import { render } from '@testing-library/react';
import { SubjectAdditionalFieldData } from '../SubjectAdditionalFieldData';
import '../../../tools/jest/setupTests';

describe('SubjectAdditionalFieldData', () => {
	it('shows a "<" that is not part of a formatting tag, and the type after it', () => {
		const fieldData = {
			type: 'Allele',
			alleleSymbol: { displayText: 'Gramd1b<tm1.1Pton' },
			primaryExternalId: 'MGI:1',
		};

		const result = render(<SubjectAdditionalFieldData fieldData={fieldData} />);

		expect(result.getByText('Gramd1b<tm1.1Pton(Allele)')).toBeInTheDocument();
	});

	it('keeps the type out of a formatting tag the symbol leaves open', () => {
		const fieldData = { type: 'Gene', geneSymbol: { displayText: 'Pax6<sup>Sey' }, primaryExternalId: 'MGI:1' };

		const { container } = render(<SubjectAdditionalFieldData fieldData={fieldData} />);

		expect(container.querySelector('sup')).toHaveTextContent(/^Sey$/);
	});
});
