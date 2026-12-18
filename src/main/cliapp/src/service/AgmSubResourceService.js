import { SubResourceService } from './SubResourceService';

/**
 * The lists an AGM holds through sub-resources of its own, such as `/agm/{id}/synonyms`.
 */
export class AgmSubResourceService extends SubResourceService {
	constructor() {
		super('agm');
	}
}
