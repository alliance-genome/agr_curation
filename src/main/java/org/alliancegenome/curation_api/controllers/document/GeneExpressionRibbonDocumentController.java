package org.alliancegenome.curation_api.controllers.document;

import org.alliancegenome.curation_api.interfaces.document.GeneExpressionRibbonDocumentInterface;
import org.alliancegenome.curation_api.model.document.builders.GeneExpressionRibbonDocumentBuilder;
import org.alliancegenome.curation_api.model.document.es.GeneExpressionRibbonSummaryDocument;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class GeneExpressionRibbonDocumentController implements GeneExpressionRibbonDocumentInterface {

	@Inject GeneExpressionRibbonDocumentBuilder builder;

	@Override
	public GeneExpressionRibbonSummaryDocument findDocument() {
		
		return builder.build();
		
	}
}
