import { BaseAuthService } from './BaseAuthService';
import { encodeIdentifier } from '../utils/utils';

export class HTPExpressionDatasetAnnotationService extends BaseAuthService {
	getHTPExpressionDatasetAnnotation(identifier) {
		return this.api.get(`/htpexpressiondatasetannotation/findBy/${encodeIdentifier(identifier)}`);
	}
}
