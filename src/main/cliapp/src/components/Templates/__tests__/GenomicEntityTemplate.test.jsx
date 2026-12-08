import { fireEvent, render } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { GenomicEntityTemplate } from '../genomicEntity/GenomicEntityTemplate';
import '../../../tools/jest/setupTests';

describe('GenomicEntityTemplate', () => {
	it('should render genomicEntity text and id when genomicEntity has geneSymbol', () => {
		const genomicEntity = {
			geneSymbol: {
				displayText: 'Gene Symbol',
			},
			curie: 'CURIE',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		const content = result.getByText('Gene Symbol (CURIE)');
		expect(content).toBeInTheDocument();
	});

	it('should render genomicEntity text and id when genomicEntity has alleleSymbol', () => {
		const genomicEntity = {
			alleleSymbol: {
				displayText: 'Allele Symbol',
			},
			curie: 'CURIE',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		const content = result.getByText('Allele Symbol (CURIE)');
		expect(content).toBeInTheDocument();
	});

	it('should render genomicEntity text and id when genomicEntity has geneFullName', () => {
		const genomicEntity = {
			geneFullName: {
				displayText: 'Gene Full Name',
			},
			curie: 'CURIE',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		const content = result.getByText('Gene Full Name (CURIE)');
		expect(content).toBeInTheDocument();
	});

	it('should render genomicEntity text and id when genomicEntity has alleleFullName', () => {
		const genomicEntity = {
			alleleFullName: {
				displayText: 'Allele Full Name',
			},
			curie: 'CURIE',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		const content = result.getByText('Allele Full Name (CURIE)');
		expect(content).toBeInTheDocument();
	});
	it('should render genomicEntity name and id when genomicEntity has name', () => {
		const genomicEntity = {
			name: 'genomicEntity Name',
			primaryExternalId: 'ID',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		const content = result.getByText('genomicEntity Name (ID)');
		expect(content).toBeInTheDocument();
	});

	it('should render genomicEntity id in a div when genomicEntity has no displayable text', () => {
		const genomicEntity = {
			curie: 'CURIE',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		const divContent = result.getByText('CURIE');
		expect(divContent).toBeInTheDocument();
	});

	it('should render null when genomicEntity is null', () => {
		const genomicEntity = null;

		const { container } = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		expect(container.firstChild).toBeNull();
	});

	it('should render <sup> tags in the HTML', async () => {
		const genomicEntity = {
			geneSymbol: {
				displayText: 'Gene <sup>Symbol</sup>',
			},
			primaryExternalId: 'ID',
		};

		const { container } = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		let superScript = container.querySelector('sup');
		expect(superScript).toBeInTheDocument();
	});

	it('should link to the detail page when detailPage is provided', () => {
		const genomicEntity = {
			alleleSymbol: {
				displayText: 'Allele Symbol',
			},
			primaryExternalId: 'ZFIN:ZDB-ALT-120806-2732',
		};

		const result = render(
			<MemoryRouter>
				<GenomicEntityTemplate genomicEntity={genomicEntity} detailPage="allele" />
			</MemoryRouter>
		);

		const link = result.getByText('Allele Symbol (ZFIN:ZDB-ALT-120806-2732)').closest('a');
		expect(link).toHaveAttribute('href', '/allele/ZFIN:ZDB-ALT-120806-2732');
		expect(link).toHaveAttribute('target', '_blank');
	});

	it('should link to the detail page when genomicEntity has no displayable text', () => {
		const genomicEntity = {
			curie: 'CURIE',
		};

		const result = render(
			<MemoryRouter>
				<GenomicEntityTemplate genomicEntity={genomicEntity} detailPage="allele" />
			</MemoryRouter>
		);

		expect(result.getByText('CURIE').closest('a')).toHaveAttribute('href', '/allele/CURIE');
	});

	it('should encode an identifier carrying URL-reserved characters into the link', () => {
		const genomicEntity = {
			primaryExternalId: 'WB:WBsf#Cjap.Contig6#376#+#SL2',
		};

		const result = render(
			<MemoryRouter>
				<GenomicEntityTemplate genomicEntity={genomicEntity} detailPage="gene" />
			</MemoryRouter>
		);

		expect(result.getByText('WB:WBsf#Cjap.Contig6#376#+#SL2').closest('a')).toHaveAttribute(
			'href',
			'/gene/WB:WBsf%23Cjap.Contig6%23376%23%2B%23SL2'
		);
	});

	it('should link to the curie while showing the primary external ID', () => {
		const genomicEntity = {
			curie: 'AGRKB:105000001495029',
			primaryExternalId: 'WB:WBsf#Cjap.Contig6#376#+#SL2',
		};

		const result = render(
			<MemoryRouter>
				<GenomicEntityTemplate genomicEntity={genomicEntity} detailPage="gene" />
			</MemoryRouter>
		);

		expect(result.getByText('WB:WBsf#Cjap.Contig6#376#+#SL2').closest('a')).toHaveAttribute(
			'href',
			'/gene/AGRKB:105000001495029'
		);
	});

	it('should not link when detailPage is not provided', () => {
		const genomicEntity = {
			alleleSymbol: {
				displayText: 'Allele Symbol',
			},
			curie: 'CURIE',
		};

		const { container } = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		expect(container.querySelector('a')).toBeNull();
	});

	it('should show a "<" that is not part of a formatting tag, and the identifier after it', () => {
		const genomicEntity = {
			alleleSymbol: { displayText: 'Gramd1b<tm1.1Pton' },
			primaryExternalId: 'MGI:7626289',
		};

		const result = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		expect(result.getByText('Gramd1b<tm1.1Pton (MGI:7626289)')).toBeInTheDocument();
	});

	it('should keep the identifier out of a formatting tag the symbol leaves open', () => {
		const genomicEntity = {
			alleleSymbol: { displayText: 'Pax6<sup>Sey' },
			primaryExternalId: 'MGI:1',
		};

		const { container } = render(<GenomicEntityTemplate genomicEntity={genomicEntity} />);

		expect(container.querySelector('sup')).toHaveTextContent(/^Sey$/);
	});
});
