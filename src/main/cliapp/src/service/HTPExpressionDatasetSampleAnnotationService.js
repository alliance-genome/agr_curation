import { BaseAuthService } from './BaseAuthService';
import { encodeIdentifier } from '../utils/utils';

export class HTPExpressionDatasetSampleAnnotationService extends BaseAuthService {
	getHTPExpressionDatasetSampleAnnotation(identifier) {
		return this.api.get(`/htpexpressiondatasetsampleannotation/findBy/${encodeIdentifier(identifier)}`);
	}
}
