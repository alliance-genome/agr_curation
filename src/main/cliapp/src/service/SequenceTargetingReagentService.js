import { BaseAuthService } from './BaseAuthService';
import { DeletionService } from './DeletionService';
import { Endpoints } from '../constants/Endpoints';
import { encodeIdentifier, getDetailIdentifier } from '../utils/utils';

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
	 * Creates an STR, which mints its AGRKB curie and gives it the curator's data provider.
	 *
	 * @param {Object} sequenceTargetingReagent the STR as the create form holds it, with its `type` and without an id
	 * @returns {Promise<Object>} the API's response, holding the created STR as `entity`
	 */
	async createSequenceTargetingReagent(sequenceTargetingReagent) {
		return this.api.post(`/${STR_PATH}`, sequenceTargetingReagent);
	}

	/**
	 * Saves an STR with its synonyms, secondary IDs, cross references, related notes and references. A missing or
	 * empty list clears the stored one. Its targeted genes are left as stored.
	 *
	 * @param {Object} sequenceTargetingReagent the STR as the table row holds it
	 * @returns {Promise<Object>} the API's response, holding the saved STR as `entity`
	 */
	async saveSequenceTargetingReagent(sequenceTargetingReagent) {
		return this.api.put(`/${STR_PATH}`, sequenceTargetingReagent);
	}

	/**
	 * Saves an STR's name, STR type, taxon, internal and obsolete, and leaves its lists as stored. A missing STR type
	 * clears the stored one.
	 *
	 * @param {Object} sequenceTargetingReagent the STR as the detail page holds it
	 * @returns {Promise<Object>} the API's response, holding the saved STR as `entity`
	 */
	async saveSequenceTargetingReagentDetail(sequenceTargetingReagent) {
		return this.api.put(`/${STR_PATH}/updateDetail`, sequenceTargetingReagent);
	}

	/**
	 * Deletes an STR with its lists and its links to the genes it targets. The API refuses one an AGM or a cassette
	 * uses.
	 *
	 * @param {Object} sequenceTargetingReagent the STR, found by its curie, else another identifier, else its database id
	 * @returns {Promise<{isSuccess: boolean, isError: boolean, message?: string}>} the outcome, with the reason for a
	 *   refusal as `message`
	 */
	async deleteSequenceTargetingReagent(sequenceTargetingReagent) {
		const identifier = getDetailIdentifier(sequenceTargetingReagent) || sequenceTargetingReagent.id;
		return new DeletionService().delete(STR_PATH, encodeIdentifier(identifier));
	}
}
