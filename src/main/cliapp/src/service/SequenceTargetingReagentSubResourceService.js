import { SubResourceService } from './SubResourceService';
import { Endpoints } from '../constants/Endpoints';

/**
 * The lists a sequence targeting reagent holds through sub-resources of its own, such as `/sqtr/{id}/synonyms`.
 */
export class SequenceTargetingReagentSubResourceService extends SubResourceService {
	constructor() {
		super(Endpoints.Entity.SEQUENCE_TARGETING_REAGENT);
	}
}
