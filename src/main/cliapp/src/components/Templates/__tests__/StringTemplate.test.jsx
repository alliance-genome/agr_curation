import { render } from '@testing-library/react';
import { StringTemplate } from '../StringTemplate';
import '../../../tools/jest/setupTests';

describe('StringTemplate', () => {
	it('should return null when value is null', () => {
		const { container } = render(<StringTemplate string={null} />);
		expect(container.firstChild).toBeNull();
	});

	it('should render the name inside the div', () => {
		const result = render(<StringTemplate string="test" />);
		expect(result.getByText('test')).toBeInTheDocument();
	});

	it('should show a "<" that is not part of a formatting tag, and the text after it', () => {
		const { container } = render(<StringTemplate string="beta-D-glucosyl-(1<->1')-ceramide <img src=x>" />);
		expect(container.firstChild).toHaveTextContent("beta-D-glucosyl-(1<->1')-ceramide <img src=x>");
		expect(container.querySelector('img')).toBeNull();
	});

	it('should render the formatting tags and links of an ontology definition', () => {
		const { container } = render(
			<StringTemplate
				string={
					'2-β-<small>D</small>-<em>O</em>-x, see <a href="https://en.wikipedia.org/wiki/SERCA" target="_blank">SERCA</a>'
				}
			/>
		);
		const cell = container.firstChild;
		expect(cell.querySelector('small')).toHaveTextContent('D');
		expect(cell.querySelector('em')).toHaveTextContent('O');
		expect(cell.querySelector('a')).toHaveAttribute('href', 'https://en.wikipedia.org/wiki/SERCA');
		expect(cell.querySelector('a')).toHaveAttribute('rel', 'noopener noreferrer');
	});
});
