package org.alliancegenome.curation_api.jobs.executors.associations;

import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.jobs.executors.LoadFileExecutor;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkManualLoad;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.StrGeneAssociationDTO;
import org.alliancegenome.curation_api.services.associations.SequenceTargetingReagentGeneAssociationService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.jbosslog.JBossLog;

/**
 * SCRUM-6718: direct (LinkML) load of the genes targeted by sequence targeting reagents, from
 * str_gene_association_ingest_set. Mirrors CassetteStrAssociationExecutor.
 *
 * Runs after the provider's Gene and STR loads, since each association needs both in the database.
 * Its cleanup covers the same associations as the FMS SQTR load's, so only one of the two runs per
 * provider until the FMS loads are retired.
 */
@JBossLog
@ApplicationScoped
public class StrGeneAssociationExecutor extends LoadFileExecutor {

	// Named by hand rather than countLabel(), which would capitalise the abbreviation STR as "Str".
	private static final String COUNT_LABEL = "STR Gene Association";

	@Inject SequenceTargetingReagentGeneAssociationService sqtrGeneAssociationService;

	@Override
	protected List<?> getIngestSet(IngestDTO ingestDto) {
		return ingestDto.getStrGeneAssociationIngestSet();
	}

	@Override
	protected Class<?> getIngestDtoClass() {
		return StrGeneAssociationDTO.class;
	}

	@Override
	protected void loadIngestSet(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {

		BulkManualLoad manual = (BulkManualLoad) bulkLoadFileHistory.getBulkLoad();
		BackendBulkDataProvider dataProvider = manual.getDataProvider();
		log.info("Running with dataProvider: " + dataProvider.name());

		List<StrGeneAssociationDTO> associations = ingestDto.getStrGeneAssociationIngestSet();

		List<Long> associationIdsLoaded = new ArrayList<>();
		List<Long> associationIdsBefore = new ArrayList<>();
		if (cleanUp) {
			associationIdsBefore.addAll(sqtrGeneAssociationService.getIdsByDataProvider(dataProvider));
		}

		bulkLoadFileHistory.getBulkLoadFile().setRecordCount(associations.size() + bulkLoadFileHistory.getBulkLoadFile().getRecordCount());
		bulkLoadFileDAO.merge(bulkLoadFileHistory.getBulkLoadFile());

		updateHistory(bulkLoadFileHistory);

		boolean success = runLoad(sqtrGeneAssociationService, bulkLoadFileHistory, dataProvider, associations, associationIdsLoaded, COUNT_LABEL);
		if (cleanUp && success) {
			runCleanup(sqtrGeneAssociationService, bulkLoadFileHistory, dataProvider.name(), associationIdsBefore, associationIdsLoaded, COUNT_LABEL);
		}
		bulkLoadFileHistory.finishLoad();
		updateHistory(bulkLoadFileHistory);
		updateExceptions(bulkLoadFileHistory);
	}

}
