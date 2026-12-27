import { BaseAuthService } from './BaseAuthService';
import { Endpoints } from '../constants/Endpoints';
import { encodeIdentifier } from '../utils/utils';

const STR_PATH = Endpoints.Entity.SEQUENCE_TARGETING_REAGENT;

/**
 * A sequence targeting reagent's own fields, read and saved through `/sqtr`. Its lists are read and saved through
 * {@link SequenceTargetingReagentSubResourceService}.
 */
export class SequenceTargetingReagentService extends BaseAuthService {
	/**
	 * Reads an STR with the fields its detail page shows.
	 *
	 * @param {string} identifier the STR's curie, primary external ID or MOD internal ID
	 * @returns {Promise<Object>} the API's response, holding the STR as `entity`, or no entity when none matches
	 */
	async getSequenceTargetingReagent(identifier) {
		return this.api.get(`/${STR_PATH}/${encodeIdentifier(identifier)}`);
	}

	/**
	 * Saves an STR's name, taxon, internal and obsolete, and leaves its lists as stored.
	 *
	 * @param {Object} sequenceTargetingReagent the STR as the detail page holds it
	 * @returns {Promise<Object>} the API's response, holding the saved STR as `entity`
	 */
	async saveSequenceTargetingReagentDetail(sequenceTargetingReagent) {
		return this.api.put(`/${STR_PATH}/updateDetail`, sequenceTargetingReagent);
	}
}
