package org.alliancegenome.curation_api.services.helpers;

import static org.alliancegenome.curation_api.constants.VariantConstants.DELETION;
import static org.alliancegenome.curation_api.constants.VariantConstants.DELINS;
import static org.alliancegenome.curation_api.constants.VariantConstants.INSERTION;
import static org.alliancegenome.curation_api.constants.VariantConstants.MNV;
import static org.alliancegenome.curation_api.constants.VariantConstants.POINT_MUTATION;
import static org.alliancegenome.curation_api.constants.VariantConstants.SUBSTITUTION;

import java.util.Objects;

import org.alliancegenome.curation_api.model.ingest.dto.fms.VariantFmsDTO;
import org.apache.commons.lang3.StringUtils;

public abstract class HgvsIdentifierHelper {

	public static String getHgvsIdentifier(VariantFmsDTO dto) {
		String start = "";
		if (dto.getStart() != null) {
			start = Integer.toString(dto.getStart());
		}
		
		String end = "";
		if (dto.getEnd() != null) {
			end = Integer.toString(dto.getEnd());
		}
	
		String refSeq = "";
		if (StringUtils.isNotBlank(dto.getGenomicReferenceSequence()) && !Objects.equals(dto.getGenomicReferenceSequence(), "N/A")) {
			refSeq = StringUtils.deleteWhitespace(dto.getGenomicReferenceSequence().toUpperCase());
		}
		
		String varSeq = "";
		if (StringUtils.isNotBlank(dto.getGenomicVariantSequence()) && !Objects.equals(dto.getGenomicVariantSequence(), "N/A")) {
			varSeq = StringUtils.deleteWhitespace(dto.getGenomicVariantSequence().toUpperCase());
		}
		
		String chrAccession = "";
		if (StringUtils.isNotBlank(dto.getSequenceOfReferenceAccessionNumber())) {
			String[] accessionParts = dto.getSequenceOfReferenceAccessionNumber().split(":");
			if (accessionParts.length == 2) {
				chrAccession = accessionParts[1];
			} else {
				chrAccession = dto.getSequenceOfReferenceAccessionNumber();
			}
		}

		String hgvs = chrAccession + ":g." + start;
		if (StringUtils.isNotBlank(dto.getType())) {
			switch (dto.getType()) {
				case SUBSTITUTION:
					hgvs = hgvs + refSeq + ">" + varSeq;
					break;
				case POINT_MUTATION:
					hgvs = hgvs + refSeq + ">" + varSeq;
					break;
				case INSERTION:
					hgvs = hgvs + "_" + end + "ins" + varSeq;
					break;
				case DELETION:
					hgvs = hgvs + "_" + end + "del";
					break;
				case MNV:
					hgvs = hgvs + "_" + end + "delins" + varSeq;
					break;
				case DELINS:
					hgvs = hgvs + "_" + end + "delins" + varSeq;
					break;
				default:
					hgvs = null;
			}
		} else {
			hgvs = null;
		}
		
		return hgvs;
	}

}
