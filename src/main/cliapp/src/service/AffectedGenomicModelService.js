import { BaseAuthService } from './BaseAuthService';
import { DeletionService } from './DeletionService';
import { Endpoints } from '../constants/Endpoints';
import { encodeIdentifier, getIdentifier } from '../utils/utils';

export class AffectedGenomicModelService extends BaseAuthService {
	saveAGM(updatedAGM) {
		return this.api.put(`/agm`, updatedAGM);
	}

	/**
	 * Saves an AGM from its detail page, leaving its synonyms, secondary IDs and STR associations as they are stored.
	 *
	 * @param {Object} updatedAGM the AGM
	 * @returns {Promise} the API's response, holding the saved AGM
	 */
	saveAGMDetail(updatedAGM) {
		return this.api.put(`/agm/updateDetail`, updatedAGM);
	}

	createAGM(newAGM) {
		return this.api.post(`/agm`, newAGM);
	}

	async deleteAGM(agm) {
		const deletionService = new DeletionService();
		return await deletionService.delete(Endpoints.Entity.AGM, agm.curie || getIdentifier(agm));
	}

	async getAGM(identifier) {
		return this.api.get(`/agm/${encodeIdentifier(identifier)}`);
	}
}
