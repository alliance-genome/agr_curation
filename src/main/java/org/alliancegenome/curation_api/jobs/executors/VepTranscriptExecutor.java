package org.alliancegenome.curation_api.jobs.executors;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.alliancegenome.curation_api.dao.PredictedVariantConsequenceDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectUpdateException.ObjectUpdateExceptionData;
import org.alliancegenome.curation_api.jobs.util.CsvSchemaBuilder;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkFMSLoad;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.ingest.dto.fms.VepTxtDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.services.PredictedVariantConsequenceService;
import org.alliancegenome.curation_api.services.associations.CuratedVariantGenomicLocationAssociationService;

import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvParser;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class VepTranscriptExecutor extends LoadFileExecutor {

	@Inject PredictedVariantConsequenceDAO predictedVariantConsequenceDAO;
	@Inject PredictedVariantConsequenceService predictedVariantConsequenceService;
	@Inject CuratedVariantGenomicLocationAssociationService curatedVariantGenomicLocationAssociationService;

	public void execLoad(BulkLoadFileHistory bulkLoadFileHistory) {
		try {

			CsvSchema vepTxtSchema = CsvSchemaBuilder.vepTxtSchema();
			CsvMapper csvMapper = new CsvMapper();
			MappingIterator<VepTxtDTO> it = csvMapper.enable(CsvParser.Feature.INSERT_NULLS_FOR_MISSING_COLUMNS).readerFor(VepTxtDTO.class).with(vepTxtSchema).readValues(new GZIPInputStream(new FileInputStream(bulkLoadFileHistory.getBulkLoadFile().getLocalFilePath())));
			List<VepTxtDTO> vepData = it.readAll();
			

			BulkFMSLoad fmsLoad = (BulkFMSLoad) bulkLoadFileHistory.getBulkLoad();
			BackendBulkDataProvider dataProvider = BackendBulkDataProvider.valueOf(fmsLoad.getFmsDataSubType());

			List<Long> consequenceIdsLoaded = new ArrayList<>();
			List<Long> consequenceIdsBefore = predictedVariantConsequenceService.getIdsByDataProvider(dataProvider);
			
			bulkLoadFileHistory.setCount(vepData.size());
			updateHistory(bulkLoadFileHistory);
			
			boolean success = runLoad(predictedVariantConsequenceService, bulkLoadFileHistory, dataProvider, vepData, consequenceIdsLoaded);
			if (success) {
				runCleanup(predictedVariantConsequenceService, bulkLoadFileHistory, dataProvider.name(), consequenceIdsBefore, consequenceIdsLoaded, "predicted variant consequences");
				String error = updateGeneLocalizationTypes(dataProvider);
				if (error != null) {
					addException(bulkLoadFileHistory, new ObjectUpdateExceptionData(null, error, null));
				}
			}
			bulkLoadFileHistory.finishLoad();
			updateHistory(bulkLoadFileHistory);
			updateExceptions(bulkLoadFileHistory);

		} catch (Exception e) {
			failLoad(bulkLoadFileHistory, e);
			e.printStackTrace();
		}
	}

	/**
	 * The bulk endpoint's load, which also sets the provider's gene localization types afterwards.
	 */
	public APIResponse runLoadApi(String dataProviderName, List<VepTxtDTO> consequenceData) {
		APIResponse response = runLoadApi(predictedVariantConsequenceService, dataProviderName, consequenceData);
		String error = updateGeneLocalizationTypes(BackendBulkDataProvider.valueOf(dataProviderName));
		if (error != null) {
			response.addErrorMessage("geneLocalizationType", error);
		}
		return response;
	}

	// SCRUM-5755: the gene localization type of a location follows from the VEP consequences of all its
	// transcripts, so the provider's locations are worked out again once they are loaded. A failure here
	// doesn't fail the consequence load, which has already succeeded: it is logged and returned.
	private String updateGeneLocalizationTypes(BackendBulkDataProvider dataProvider) {
		try {
			int changed = curatedVariantGenomicLocationAssociationService.updateGeneLocalizationTypes(dataProvider);
			Log.info("Gene localization type changed on " + changed + " " + dataProvider.name() + " variant locations");
			return null;
		} catch (Exception e) {
			String error = "Updating the gene localization types failed: " + unwrapExceptionMessage(e);
			Log.error(error, e);
			return error;
		}
	}

}
