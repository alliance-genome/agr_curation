import { AffectedGenomicModelService } from '../AffectedGenomicModelService';
import { AlleleService } from '../AlleleService';
import { CassetteService } from '../CassetteService';
import { ConstructService } from '../ConstructService';
import { GeneService } from '../GeneService';
import { HTPExpressionDatasetAnnotationService } from '../HTPExpressionDatasetAnnotationService';
import { HTPExpressionDatasetSampleAnnotationService } from '../HTPExpressionDatasetSampleAnnotationService';
import { TransgenicToolService } from '../TransgenicToolService';
import { VariantService } from '../VariantService';

const RESERVED_IDENTIFIER = 'WB:WBsf#Cjap.Contig6#376#+#SL2';
const ENCODED_IDENTIFIER = 'WB:WBsf%23Cjap.Contig6%23376%23%2B%23SL2';

describe('entity GET by identifier', () => {
	it.each([
		['getGene', GeneService, '/gene/'],
		['getAllele', AlleleService, '/allele/'],
		['getVariant', VariantService, '/variant/'],
		['getAGM', AffectedGenomicModelService, '/agm/'],
		['getConstruct', ConstructService, '/construct/'],
		['getCassette', CassetteService, '/cassette/'],
		['getTransgenicTool', TransgenicToolService, '/transgenic-tool/'],
		[
			'getHTPExpressionDatasetAnnotation',
			HTPExpressionDatasetAnnotationService,
			'/htpexpressiondatasetannotation/findBy/',
		],
		[
			'getHTPExpressionDatasetSampleAnnotation',
			HTPExpressionDatasetSampleAnnotationService,
			'/htpexpressiondatasetsampleannotation/findBy/',
		],
	])('%s encodes the identifier into the path', async (method, ServiceClass, pathPrefix) => {
		const service = new ServiceClass();
		const get = vi.fn(() => Promise.resolve({ data: {} }));
		service.api = { get };

		await service[method](RESERVED_IDENTIFIER);

		expect(get).toHaveBeenCalledWith(`${pathPrefix}${ENCODED_IDENTIFIER}`);
	});
});
