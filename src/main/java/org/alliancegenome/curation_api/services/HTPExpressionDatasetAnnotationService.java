package org.alliancegenome.curation_api.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.dao.HTPExpressionDatasetAnnotationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.interfaces.crud.BaseUpsertServiceInterface;
import org.alliancegenome.curation_api.model.entities.HTPExpressionDatasetAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.HTPExpressionDatasetAnnotationDTO;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;
import org.alliancegenome.curation_api.services.validation.dto.HTPExpressionDatasetAnnotationDTOValidator;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class HTPExpressionDatasetAnnotationService extends BaseEntityCrudService<HTPExpressionDatasetAnnotation, HTPExpressionDatasetAnnotationDAO> implements BaseUpsertServiceInterface<HTPExpressionDatasetAnnotation, HTPExpressionDatasetAnnotationDTO> {

	@Inject HTPExpressionDatasetAnnotationDAO htpExpressionDatasetAnnotationDAO;
	@Inject HTPExpressionDatasetAnnotationDTOValidator htpExpressionDatasetAnnotationDtoValidator;
	@Inject CurieMintService curieMintService;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(htpExpressionDatasetAnnotationDAO);
	}

	// SCRUM-6714: direct-submission upsert, the sole upsert and the one satisfying
	// BaseUpsertServiceInterface. HTPExpressionDatasetAnnotationExecutor passes this method reference
	// directly to the shared runLoad(...), which only needs the (dto, provider) -> response shape.
	@Override
	@Transactional
	public ObjectResponse<HTPExpressionDatasetAnnotation> upsert(HTPExpressionDatasetAnnotationDTO htpExpressionDatasetAnnotationData, BackendBulkDataProvider backendBulkDataProvider) throws ValidationException {
		return htpExpressionDatasetAnnotationDtoValidator.validateHTPExpressionDatasetAnnotationDTO(htpExpressionDatasetAnnotationData, backendBulkDataProvider);
	}

	public List<Long> getAnnotationIdsByDataProvider(String dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.DATA_PROVIDER, dataProvider);
		List<Long> ids = htpExpressionDatasetAnnotationDAO.findIdsByParams(params);
		ids.removeIf(Objects::isNull);
		return ids;
	}

	public List<Long> getAllHTPDatasetSearchResultIds() {
		return htpExpressionDatasetAnnotationDAO.getAllHTPDatasetSearchResultIds();
	}

	public List<HTPExpressionDatasetAnnotation> findByIds(List<Long> ids) {
		return htpExpressionDatasetAnnotationDAO.findByIds(ids);
	}

	// SCRUM-6463 — mint on the curator create paths. Both are exposed as REST endpoints (POST / and
	// POST /multiple), so both need it. The bulk upsert path mints in
	// HTPExpressionDatasetAnnotationDTOValidator instead, which is where the persist lives for that
	// route.
	@Override
	@Transactional
	public ObjectResponse<HTPExpressionDatasetAnnotation> create(HTPExpressionDatasetAnnotation uiEntity) {
		curieMintService.mintCurieIfAbsent(uiEntity);
		return super.create(uiEntity);
	}

	@Override
	@Transactional
	public ObjectListResponse<HTPExpressionDatasetAnnotation> create(List<HTPExpressionDatasetAnnotation> uiEntities) {
		uiEntities.forEach(uiEntity -> curieMintService.mintCurieIfAbsent(uiEntity));
		return super.create(uiEntities);
	}
}