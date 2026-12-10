package org.alliancegenome.curation_api.services.validation.dto.fms;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.constants.OntologyConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.GeneExpressionAnnotationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.AnatomicalSite;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.ExpressionPattern;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.GeneExpressionAnnotation;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.TemporalContext;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.ontology.AnatomicalTerm;
import org.alliancegenome.curation_api.model.entities.ontology.GOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.MMOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.OntologyTerm;
import org.alliancegenome.curation_api.model.entities.ontology.StageTerm;
import org.alliancegenome.curation_api.model.entities.ontology.UBERONTerm;
import org.alliancegenome.curation_api.model.ingest.dto.fms.ConsolidatedGeneExpressionFmsDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.CrossReferenceFmsDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.UberonSlimTermDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.WhenExpressedFmsDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.WhereExpressedFmsDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.GeneService;
import org.alliancegenome.curation_api.services.OrganizationService;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.VocabularyTermService;
import org.alliancegenome.curation_api.services.helpers.annotations.GeneExpressionAnnotationUniqueIdHelper;
import org.alliancegenome.curation_api.services.ontology.AnatomicalTermService;
import org.alliancegenome.curation_api.services.ontology.GoTermService;
import org.alliancegenome.curation_api.services.ontology.MmoTermService;
import org.alliancegenome.curation_api.services.ontology.OntologyTermService;
import org.alliancegenome.curation_api.services.ontology.StageTermService;
import org.alliancegenome.curation_api.services.ontology.UberonTermService;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.Hibernate;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class GeneExpressionAnnotationFmsDTOValidator {

	@Inject GeneService geneService;
	@Inject MmoTermService mmoTermService;
	@Inject ReferenceService referenceService;
	@Inject GeneExpressionAnnotationUniqueIdHelper geneExpressionAnnotationUniqueIdHelper;
	@Inject GeneExpressionAnnotationDAO geneExpressionAnnotationDAO;
	@Inject OrganizationService organizationService;
	@Inject VocabularyTermService vocabularyTermService;
	@Inject AnatomicalTermService anatomicalTermService;
	@Inject GoTermService goTermService;
	@Inject UberonTermService uberonTermService;
	@Inject StageTermService stageTermService;
	@Inject OntologyTermService ontologyTermService;
	@Inject CrossReferenceFmsDTOValidator crossReferenceFmsDTOValidator;

	public ObjectResponse<GeneExpressionAnnotation> validateAnnotation(ConsolidatedGeneExpressionFmsDTO consolidatedGeneExpressionFmsDTO, BackendBulkDataProvider dataProvider, Map<String, Set<String>> experiments, Map<String, Set<CrossReferenceFmsDTO>> crossReferences) throws ValidationException {
		ObjectResponse<GeneExpressionAnnotation> response = new ObjectResponse<>();
		GeneExpressionAnnotation geneExpressionAnnotation = new GeneExpressionAnnotation();
		String uniqueId = "empty";
		String referenceCurie = "empty";

		ObjectResponse<Reference> singleReferenceResponse = validateEvidence(consolidatedGeneExpressionFmsDTO);
		if (singleReferenceResponse.hasErrors()) {
			response.addErrorMessage("singleReference", singleReferenceResponse.errorMessagesString());
		} else {
			referenceCurie = singleReferenceResponse.getEntity().getCurie();
			uniqueId = geneExpressionAnnotationUniqueIdHelper.generateUniqueId(consolidatedGeneExpressionFmsDTO, referenceCurie);
			SearchResponse<GeneExpressionAnnotation> annotationDB = geneExpressionAnnotationDAO.findByField("uniqueId", uniqueId);
			if (annotationDB != null && annotationDB.getSingleResult() != null) {
				geneExpressionAnnotation = annotationDB.getSingleResult();
			} else {
				geneExpressionAnnotation.setUniqueId(uniqueId);
			}
			geneExpressionAnnotation.setEvidenceItem(singleReferenceResponse.getEntity());
		}

		if (geneExpressionAnnotation.getExpressionPattern() == null) {
			geneExpressionAnnotation.setExpressionPattern(new ExpressionPattern());
		}

		if (dataProvider.name().equals("ZFIN")) {
			if (ObjectUtils.isNotEmpty(consolidatedGeneExpressionFmsDTO.getCrossReferences())) {
				Set<CrossReference> validatedCrossRefs = new HashSet<>();
				for (CrossReferenceFmsDTO crossRefDto : consolidatedGeneExpressionFmsDTO.getCrossReferences()) {
					ObjectResponse<List<CrossReference>> crossRefResponse = crossReferenceFmsDTOValidator.validateCrossReferenceFmsDTO(crossRefDto);
					if (crossRefResponse.hasErrors()) {
						response.addErrorMessage("cross_references", crossRefResponse.errorMessagesString());
						break;
					} else {
						validatedCrossRefs.addAll(crossRefResponse.getEntity());
					}
				}
				if (geneExpressionAnnotation.getCrossReferences() == null) {
					geneExpressionAnnotation.setCrossReferences(validatedCrossRefs.stream().toList());
				} else {
					geneExpressionAnnotation.getCrossReferences().clear();
					geneExpressionAnnotation.getCrossReferences().addAll(validatedCrossRefs);
				}
			}
		}

		if (ObjectUtils.isEmpty(consolidatedGeneExpressionFmsDTO.getGeneId())) {
			response.addErrorMessage("geneId - ", ValidationConstants.REQUIRED_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getGeneId() + ")");
		} else {
			Gene expressionAnnotationSubject = geneService.findByIdentifierString(consolidatedGeneExpressionFmsDTO.getGeneId());
			if (expressionAnnotationSubject == null) {
				response.addErrorMessage("geneId - ", ValidationConstants.INVALID_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getGeneId() + ")");
			} else {
				geneExpressionAnnotation.setExpressionAnnotationSubject(expressionAnnotationSubject);
			}
		}

		if (ObjectUtils.isEmpty(consolidatedGeneExpressionFmsDTO.getDateAssigned())) {
			response.addErrorMessage("dateAssigned - ", ValidationConstants.REQUIRED_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getDateAssigned() + ")");
		} else {
			OffsetDateTime creationDate = null;
			try {
				creationDate = OffsetDateTime.parse(consolidatedGeneExpressionFmsDTO.getDateAssigned());
			} catch (DateTimeParseException e) {
				response.addErrorMessage("dateAssigned", ValidationConstants.INVALID_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getDateAssigned() + ")");
			}
			geneExpressionAnnotation.setDateCreated(creationDate);
		}

		if (ObjectUtils.isEmpty(consolidatedGeneExpressionFmsDTO.getAssay())) {
			response.addErrorMessage("assay - ", ValidationConstants.REQUIRED_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getAssay() + ")");
		} else {
			MMOTerm expressionAssayUsed = mmoTermService.findByCurie(consolidatedGeneExpressionFmsDTO.getAssay());
			if (expressionAssayUsed == null) {
				response.addErrorMessage("assay - ", ValidationConstants.INVALID_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getAssay() + ")");
			} else {
				geneExpressionAnnotation.setExpressionAssayUsed(expressionAssayUsed);
			}
		}

		ObjectResponse<AnatomicalSite> anatomicalSiteObjectResponse = validateAnatomicalSite(consolidatedGeneExpressionFmsDTO.getWhereExpressed());
		if (anatomicalSiteObjectResponse.hasErrors()) {
			response.addErrorMessage("expressionPattern", anatomicalSiteObjectResponse.errorMessagesString());
		} else {
			geneExpressionAnnotation.setWhereExpressedStatement(consolidatedGeneExpressionFmsDTO.getWhereExpressed().getWhereExpressedStatement());
			AnatomicalSite anatomicalSite = updateAnatomicalSite(anatomicalSiteObjectResponse, geneExpressionAnnotation.getExpressionPattern().getWhereExpressed());
			geneExpressionAnnotation.getExpressionPattern().setWhereExpressed(anatomicalSite);
		}

		ObjectResponse<TemporalContext> temporalContextObjectResponse = validateTemporalContext(consolidatedGeneExpressionFmsDTO.getWhenExpressed());
		if (temporalContextObjectResponse.hasErrors()) {
			response.addErrorMessage("expressionPattern", temporalContextObjectResponse.errorMessagesString());
		} else {
			geneExpressionAnnotation.setWhenExpressedStageName(consolidatedGeneExpressionFmsDTO.getWhenExpressed().getStageName());
			TemporalContext temporalContext = updateTemporalContext(temporalContextObjectResponse, geneExpressionAnnotation.getExpressionPattern().getWhenExpressed());
			geneExpressionAnnotation.getExpressionPattern().setWhenExpressed(temporalContext);
		}

		geneExpressionAnnotation.setDataProvider(organizationService.getByAbbr(dataProvider.sourceOrganization).getEntity());
		geneExpressionAnnotation.setRelation(vocabularyTermService.getTermInVocabulary(VocabularyConstants.GENE_EXPRESSION_VOCABULARY, VocabularyConstants.GENE_EXPRESSION_RELATION_TERM).getEntity());
		geneExpressionAnnotation.setObsolete(false);
		geneExpressionAnnotation.setInternal(false);

		if (response.hasErrors()) {
			throw new ObjectValidationException(consolidatedGeneExpressionFmsDTO, response.errorMessagesString());
		}
		String experimentId = geneExpressionAnnotationUniqueIdHelper.generateExperimentId(consolidatedGeneExpressionFmsDTO, referenceCurie);
		if (experiments.containsKey(experimentId)) {
			experiments.get(experimentId).add(uniqueId);
		} else {
			Set<String> expressionIds = new HashSet<>();
			expressionIds.add(uniqueId);
			experiments.put(experimentId, expressionIds);
		}
		if (dataProvider.name().equals("WB") || dataProvider.name().equals("MGI")) {
			if (crossReferences.containsKey(experimentId)) {
				crossReferences.get(experimentId).addAll(consolidatedGeneExpressionFmsDTO.getCrossReferences());
			} else {
				Set<CrossReferenceFmsDTO> experimentCrossReferences = new HashSet<>(consolidatedGeneExpressionFmsDTO.getCrossReferences());
				crossReferences.put(experimentId, experimentCrossReferences);
			}
		}
		
		response.setEntity(geneExpressionAnnotation);
		
		return response;
	}

	protected ObjectResponse<TemporalContext> validateTemporalContext(WhenExpressedFmsDTO whenExpressedDTO) {
		ObjectResponse<TemporalContext> response = new ObjectResponse<>();
		TemporalContext temporalContext = new TemporalContext();
		if (ObjectUtils.isEmpty(whenExpressedDTO)) {
			response.addErrorMessage("whenExpressed - ", ValidationConstants.REQUIRED_MESSAGE + " (" + whenExpressedDTO + ")");
			return response;
		} else {
			String stageName = whenExpressedDTO.getStageName();
			if (ObjectUtils.isEmpty(stageName)) {
				response.addErrorMessage("whenExpressed - whenExpressedStageName", ValidationConstants.REQUIRED_MESSAGE + " (" + stageName + ")");
			}
			String stageTermId = whenExpressedDTO.getStageTermId();
			if (!ObjectUtils.isEmpty(stageTermId)) {
				StageTerm stageTerm = stageTermService.findByCurie(stageTermId);
				if (stageTerm == null) {
					response.addErrorMessage("whenExpressed - stageTermId", ValidationConstants.INVALID_MESSAGE + " (" + stageTermId + ")");
				} else {
					temporalContext.setDevelopmentalStageStart(stageTerm);
				}
			}
			if (!ObjectUtils.isEmpty(whenExpressedDTO.getStageUberonSlimTerm())) {
				if (!ObjectUtils.isEmpty(whenExpressedDTO.getStageUberonSlimTerm().getUberonTerm())) {
					String stageUberonSlimTermId = whenExpressedDTO.getStageUberonSlimTerm().getUberonTerm();
					if (!ObjectUtils.isEmpty(stageUberonSlimTermId)) {
						VocabularyTerm stageUberonSlimTerm = vocabularyTermService.getTermInVocabulary(VocabularyConstants.STAGE_UBERON_SLIM_TERMS, stageUberonSlimTermId).getEntity();
						if (stageUberonSlimTerm == null) {
							response.addErrorMessage("whenExpressed - stageUberonSlimTermId", ValidationConstants.INVALID_MESSAGE + " (" + stageUberonSlimTermId + ")");
						} else {
							temporalContext.setStageUberonSlimTerms(List.of(stageUberonSlimTerm));
						}
					}
				}
			}
			response.setEntity(temporalContext);
		}
		return response;
	}

	protected ObjectResponse<AnatomicalSite> validateAnatomicalSite(WhereExpressedFmsDTO whereExpressedDTO) {
		ObjectResponse<AnatomicalSite> response = new ObjectResponse<>();
		AnatomicalSite anatomicalSite = new AnatomicalSite();
		if (ObjectUtils.isEmpty(whereExpressedDTO)) {
			response.addErrorMessage("whereExpressed - ", ValidationConstants.REQUIRED_MESSAGE + " (" + whereExpressedDTO + ")");
		} else {
			if (ObjectUtils.isEmpty(whereExpressedDTO.getWhereExpressedStatement())) {
				response.addErrorMessage("whereExpressed - whereExpressedStatement", ValidationConstants.REQUIRED_MESSAGE + " (" + whereExpressedDTO.getWhereExpressedStatement() + ")");
				return response;
			}

			boolean lackAnatomicalStructureTermId = ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalStructureTermId());
			boolean lackStructureUberonSlimTermIds = ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalStructureUberonSlimTermIds());
			boolean lackCellularComponentId = ObjectUtils.isEmpty(whereExpressedDTO.getCellularComponentTermId());

			if ((lackAnatomicalStructureTermId || lackStructureUberonSlimTermIds) && lackCellularComponentId) {
				response.addErrorMessage("whereExpressed - MUST HAVe (anatomicalStructureTermId and anatomicalStructureUberonSlimTermIds) or cellularComponentTermId", ValidationConstants.REQUIRED_MESSAGE + " (" + whereExpressedDTO + ")");
			}

			if (!lackAnatomicalStructureTermId) {
				AnatomicalTerm anatomicalStructureTerm = anatomicalTermService.findByCurie(whereExpressedDTO.getAnatomicalStructureTermId());
				if (anatomicalStructureTerm == null) {
					response.addErrorMessage("whereExpressed - anatomicalStructureTermId", ValidationConstants.INVALID_MESSAGE + " (" + whereExpressedDTO.getAnatomicalStructureTermId() + ")");
				} else {
					anatomicalSite.setAnatomicalStructure(anatomicalStructureTerm);
				}
			}

			if (!ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalSubStructureTermId())) {
				AnatomicalTerm anatomicalSubStructureTerm = anatomicalTermService.findByCurie(whereExpressedDTO.getAnatomicalSubStructureTermId());
				if (anatomicalSubStructureTerm == null) {
					response.addErrorMessage("whereExpressed - anatomicalSubStructureTermId", ValidationConstants.INVALID_MESSAGE + " (" + whereExpressedDTO.getAnatomicalSubStructureTermId() + ")");
				} else {
					anatomicalSite.setAnatomicalSubstructure(anatomicalSubStructureTerm);
				}
			}

			if (!lackCellularComponentId) {
				GOTerm cellularComponent = goTermService.findByCurie(whereExpressedDTO.getCellularComponentTermId());
				if (cellularComponent == null) {
					response.addErrorMessage("whereExpressed - cellularComponentTermId", ValidationConstants.INVALID_MESSAGE + " (" + whereExpressedDTO.getCellularComponentTermId() + ")");
				} else {
					List<GOTerm> cellularComponentRibbons = goTermService.findSubsetTerms(cellularComponent, "goslim_agr");
					if (cellularComponentRibbons == null) {
						anatomicalSite.setCellularComponentOther(true);
					} else {
						anatomicalSite.setCellularComponentOther(false);
						anatomicalSite.setCellularComponentRibbonTerms(cellularComponentRibbons);
					}
					anatomicalSite.setCellularComponentTerm(cellularComponent);
				}
			}

			if (!ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalStructureQualifierTermId())) {
				String anatomicalstructurequalifiertermId = whereExpressedDTO.getAnatomicalStructureQualifierTermId();
				if (vocabularyTermService.getTermInVocabularyTermSet(VocabularyConstants.ANATOMICAL_STRUCTURE_QUALIFIER, anatomicalstructurequalifiertermId) != null) {
					OntologyTerm anatomicalStructureQualifierTerm = ontologyTermService.findByCurieOrSecondaryId(anatomicalstructurequalifiertermId);
					if (anatomicalStructureQualifierTerm == null) {
						response.addErrorMessage("whereExpressed - anatomicalStructureQualifierTermId", ValidationConstants.INVALID_MESSAGE + " (" + anatomicalstructurequalifiertermId + ")");
					} else {
						anatomicalSite.setAnatomicalStructureQualifiers(List.of(anatomicalStructureQualifierTerm));
					}
				}
			}

			if (!ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalSubStructureQualifierTermId())) {
				String anatomicalsubstructurequalifierId = whereExpressedDTO.getAnatomicalSubStructureQualifierTermId();
				if (vocabularyTermService.getTermInVocabularyTermSet(VocabularyConstants.ANATOMICAL_SUBSTRUCTURE_QUALIFIER, anatomicalsubstructurequalifierId) != null) {
					OntologyTerm anatomicalSubStructureQualifierTerm = ontologyTermService.findByCurieOrSecondaryId(anatomicalsubstructurequalifierId);
					if (anatomicalSubStructureQualifierTerm == null) {
						response.addErrorMessage("whereExpressed - anatomicalSubStructureQualifierTermId", ValidationConstants.INVALID_MESSAGE + " (" + anatomicalsubstructurequalifierId + ")");
					} else {
						anatomicalSite.setAnatomicalSubstructureQualifiers(List.of(anatomicalSubStructureQualifierTerm));
					}
				}
			}

			if (!ObjectUtils.isEmpty(whereExpressedDTO.getCellularComponentQualifierTermId())) {
				String cellularComponentQualifierTermId = whereExpressedDTO.getCellularComponentQualifierTermId();
				if (vocabularyTermService.getTermInVocabularyTermSet(VocabularyConstants.CELLULAR_COMPONENT_QUALIFIER, cellularComponentQualifierTermId) != null) {
					OntologyTerm cellularComponentQualifierTerm = ontologyTermService.findByCurieOrSecondaryId(cellularComponentQualifierTermId);
					if (cellularComponentQualifierTerm == null) {
						response.addErrorMessage("whereExpressed - cellularComponentQualifierTermId", ValidationConstants.INVALID_MESSAGE + " (" + cellularComponentQualifierTermId + ")");
					} else {
						anatomicalSite.setCellularComponentQualifiers(List.of(cellularComponentQualifierTerm));
					}
				}
			}

			if (!ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalStructureUberonSlimTermIds())) {
				List<UberonSlimTermDTO> anatomicalStructureUberonSlimTermIds = whereExpressedDTO.getAnatomicalStructureUberonSlimTermIds();
				List<UBERONTerm> uberonTerms = new ArrayList<>();
				for (UberonSlimTermDTO uberonSlimTermDTO: anatomicalStructureUberonSlimTermIds) {
					if (!uberonSlimTermDTO.getUberonTerm().equals(OntologyConstants.UBERON_OTHER)) {
						UBERONTerm uberonTerm = uberonTermService.getByCurie(uberonSlimTermDTO.getUberonTerm()).getEntity();
						if (uberonTerm == null) {
							response.addErrorMessage("whereExpressed - anatomicalStructureUberonSlimTermId", ValidationConstants.INVALID_MESSAGE + " (" + uberonSlimTermDTO.getUberonTerm() + ")");
						} else {
							uberonTerms.add(uberonTerm);
						}
					} else {
						anatomicalSite.setAnatomicalStructureUberonTermOther(true);
					}
				}
				anatomicalSite.setAnatomicalStructureUberonTerms(uberonTerms);
			}

			if (!ObjectUtils.isEmpty(whereExpressedDTO.getAnatomicalSubStructureUberonSlimTermIds())) {
				List<UberonSlimTermDTO> anatomicalSubStructureUberonSlimTermIds = whereExpressedDTO.getAnatomicalSubStructureUberonSlimTermIds();
				List<UBERONTerm> uberonTerms = new ArrayList<>();
				for (UberonSlimTermDTO uberonSlimTermDTO : anatomicalSubStructureUberonSlimTermIds) {
					if (!uberonSlimTermDTO.getUberonTerm().equals(OntologyConstants.UBERON_OTHER)) {
						UBERONTerm uberonTerm = uberonTermService.getByCurie(uberonSlimTermDTO.getUberonTerm()).getEntity();
						if (uberonTerm == null) {
							response.addErrorMessage("whereExpressed - anatomicalSubStructureUberonSlimTermId", ValidationConstants.INVALID_MESSAGE + " (" + uberonSlimTermDTO.getUberonTerm() + ")");
						} else {
							uberonTerms.add(uberonTerm);
						}
					} else {
						anatomicalSite.setAnatomicalSubStructureUberonTermOther(true);
					}
				}
				anatomicalSite.setAnatomicalSubstructureUberonTerms(uberonTerms);
			}
			response.setEntity(anatomicalSite);
		}
		return response;
	}

	private ObjectResponse<Reference> validateEvidence(ConsolidatedGeneExpressionFmsDTO consolidatedGeneExpressionFmsDTO) {
		ObjectResponse<Reference> response = new ObjectResponse<>();

		if (ObjectUtils.isEmpty(consolidatedGeneExpressionFmsDTO.getEvidence())) {
			response.addErrorMessage("evidence - ", ValidationConstants.REQUIRED_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getEvidence() + ")");
		} else {
			if (StringUtils.isEmpty(consolidatedGeneExpressionFmsDTO.getEvidence().getPublicationId())) {
				response.addErrorMessage("evidence - publicationId", ValidationConstants.REQUIRED_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getEvidence().getPublicationId() + ")");
			} else {
				Reference reference = referenceService.retrieveFromDbOrLiteratureService(consolidatedGeneExpressionFmsDTO.getEvidence().getPublicationId());
				if (reference == null) {
					response.addErrorMessage("evidence - publicationId", ValidationConstants.INVALID_MESSAGE + " (" + consolidatedGeneExpressionFmsDTO.getEvidence().getPublicationId() + ")");
				} else {
					response.setEntity(reference);
				}
			}
		}
		return response;
	}

	protected TemporalContext updateTemporalContext(ObjectResponse<TemporalContext> temporalContextObjectResponse, TemporalContext whenExpressed) {
		TemporalContext temporalContext = temporalContextObjectResponse.getEntity();
		TemporalContext temporalContextDB = whenExpressed;
		if (temporalContextDB == null) {
			temporalContextDB = new TemporalContext();
		}
		temporalContextDB.setDevelopmentalStageStart(temporalContext.getDevelopmentalStageStart());
		temporalContextDB.setStageUberonSlimTerms(temporalContext.getStageUberonSlimTerms());
		return temporalContextDB;
	}

	private AnatomicalSite updateAnatomicalSite(ObjectResponse<AnatomicalSite> anatomicalSiteObjectResponse, AnatomicalSite whereExpressed) {
		AnatomicalSite anatomicalSite = anatomicalSiteObjectResponse.getEntity();
		AnatomicalSite anatomicalSiteDB = whereExpressed;
		if (anatomicalSiteDB == null) {
			anatomicalSiteDB = new AnatomicalSite();
		}
		anatomicalSiteDB.setCellularComponentTerm(anatomicalSite.getCellularComponentTerm());
		
		if (anatomicalSite.getCellularComponentRibbonTerms() == null || anatomicalSite.getCellularComponentRibbonTerms().isEmpty()) {
			if (anatomicalSiteDB.getCellularComponentRibbonTerms() != null) {
				Hibernate.initialize(anatomicalSiteDB.getCellularComponentRibbonTerms());
				anatomicalSiteDB.getCellularComponentRibbonTerms().clear();
			}
		} else {
			if (anatomicalSiteDB.getCellularComponentRibbonTerms() == null) {
				anatomicalSiteDB.setCellularComponentRibbonTerms(new ArrayList<>());
			} else {
				Hibernate.initialize(anatomicalSiteDB.getCellularComponentRibbonTerms());
			}

			List<GOTerm> currentTerms = anatomicalSiteDB.getCellularComponentRibbonTerms();
			List<GOTerm> newTerms = anatomicalSite.getCellularComponentRibbonTerms();

			currentTerms.removeIf(term -> !newTerms.contains(term));

			for (GOTerm term : newTerms) {
				if (!currentTerms.contains(term)) {
					currentTerms.add(term);
				}
			}
		}

		anatomicalSiteDB.setCellularComponentOther(anatomicalSite.getCellularComponentOther());
		anatomicalSiteDB.setAnatomicalStructure(anatomicalSite.getAnatomicalStructure());
		anatomicalSiteDB.setAnatomicalSubstructure(anatomicalSite.getAnatomicalSubstructure());
		anatomicalSiteDB.setAnatomicalStructureQualifiers(anatomicalSite.getAnatomicalStructureQualifiers());
		anatomicalSiteDB.setAnatomicalSubstructureQualifiers(anatomicalSite.getAnatomicalSubstructureQualifiers());
		anatomicalSiteDB.setCellularComponentQualifiers(anatomicalSite.getCellularComponentQualifiers());
		anatomicalSiteDB.setAnatomicalStructureUberonTerms(anatomicalSite.getAnatomicalStructureUberonTerms());
		anatomicalSiteDB.setAnatomicalSubstructureUberonTerms(anatomicalSite.getAnatomicalSubstructureUberonTerms());
		anatomicalSiteDB.setAnatomicalStructureUberonTermOther(anatomicalSite.getAnatomicalStructureUberonTermOther());
		anatomicalSiteDB.setAnatomicalSubStructureUberonTermOther(anatomicalSite.getAnatomicalSubStructureUberonTermOther());
		return anatomicalSiteDB;
	}
}
