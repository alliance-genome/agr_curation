package org.alliancegenome.curation_api.view;

public class CurationView {

	// Curation Views

	public static class FieldsOnly {
	}

	public static class FieldsAndLists extends FieldsOnly {
	}

	public static class OntologyTermClosureView {
	}

	public static class ConditionRelationView extends FieldsOnly {
	}

	public static class ConditionRelationCreateView extends ConditionRelationView {
	}

	public static class ConditionRelationUpdateView extends ConditionRelationView {
	}

	public static class VocabularyTermView extends FieldsOnly {
	}

	public static class VocabularyView extends FieldsOnly {
	}

	public static class VocabularyTermUpdate extends FieldsOnly {
	}

	public static class VocabularyTermSetView extends FieldsOnly {
	}

	public static class ResourceDescriptorView extends FieldsOnly {
	}

	public static class ResourceDescriptorPageView extends FieldsOnly {
	}

	public static class CrossReferenceView extends FieldsOnly {
	}

	public static class ReferenceView extends FieldsOnly {
	}

	public static class NoteView extends FieldsAndLists {
	}

	public static class ReportHistory extends FieldsOnly {
	}

	public static class ConstructView extends FieldsOnly {
	}



	/** SCRUM-6535: the new Constructs model (epic SCRUM-6382). */
	public static class CassetteView extends FieldsOnly {
	}

	/**
	 * SCRUM-6759: the cassette table's /search and /find. Everything FieldsAndLists has, plus the cassette's
	 * component lists, which are no longer in FieldsAndLists: a cassette nested in a construct row (construct
	 * search, FieldsAndLists) leaves them out, a cassette row keeps them.
	 */
	public static class CassetteSearchView extends FieldsAndLists {
	}

	public static class CassetteDetailView extends CassetteView {
	}

	public static class TransgenicToolView extends FieldsOnly {
	}

	public static class TransgenicToolDetailView extends TransgenicToolView {
	}

	// Transgenic tool - transgenic tool associations on their own (/transgenictooltransgenictoolassociation/find
	// and /findBy), with both tools, which have their fields only
	public static class TransgenicToolTransgenicToolAssociationView extends FieldsOnly {
	}

	/** SCRUM-6942: nucleic-acid reagents (DNA clones, PCR products, oligos) and their supporting records. */
	public static class NucleicAcidReagentView extends FieldsOnly {
	}

	public static class DiseaseAnnotation extends FieldsOnly {
	}

	public static class DiseaseAnnotationUpdate extends DiseaseAnnotation {
	}

	public static class DiseaseAnnotationCreate extends DiseaseAnnotation {
	}

	public static class PhenotypeAnnotationView extends FieldsOnly {
	}

	public static class PhenotypeAnnotationUpdate extends PhenotypeAnnotationView {
	}

	public static class PhenotypeAnnotationCreate extends PhenotypeAnnotationView {
	}

	public static class AffectedGenomicModelView extends FieldsOnly {
	}

	public static class AffectedGenomicModelDetailView extends AffectedGenomicModelView {
	}

	public static class AlleleView extends FieldsOnly {
	}

	// The allele and gene detail endpoints: only the fields tagged with this view or a subclass of it
	public static class EntityDetailView {
	}

	public static class AlleleDetailView extends EntityDetailView {
	}

	public static class AlleleGeneAssociationView extends AlleleDetailView {
	}

	public static class SequenceTargetingReagentView extends FieldsOnly {
	}

	public static class SequenceTargetingReagentDetailView extends SequenceTargetingReagentView {
	}

	/**
	 * An STR's targeted genes as its detail page lists them: each association's relation, gene and evidence, without
	 * the gene's own lists.
	 */
	public static class SequenceTargetingReagentGeneAssociationListView extends FieldsOnly {
	}

	// STR gene associations on their own (/sqtrgeneassociation/find and /findBy), with their STR and gene
	public static class SequenceTargetingReagentGeneAssociationView extends SequenceTargetingReagentView {
	}

	public static class AlleleUpdate extends AlleleView {
	}

	public static class AlleleCreate extends AlleleView {
	}

	public static class GeneView extends FieldsOnly {
	}

	// The gene detail endpoints: the gene's own single-value fields, but none of its lists or associations
	public static class GeneDetailView extends EntityDetailView {
	}

	// The construct detail endpoints: the construct's own single-value fields, but none of its lists or associations
	public static class ConstructDetailView extends EntityDetailView {
	}

	public static class GeneUpdate extends GeneView {
	}

	public static class GeneCreate extends GeneView {
	}

	public static class VariantView extends FieldsOnly {
	}

	public static class VariantUpdate extends GeneView {
	}

	public static class VariantCreate extends GeneView {
	}

	public static class VariantDetailView extends VariantView {
	}

	// SCRUM-6757: the HGVS export of a data provider's variants (/variant/export/{dataProvider})
	public static class ModVariantView {
	}

	public static class SpeciesView extends FieldsOnly {
	}

	public static class GeneInteractionView extends FieldsOnly {
	}

	public static class GeneExpressionAnnotationView extends FieldsOnly {
	}

	public static class PersonSettingView {
	}

	public static class PrivateOnlyView {
	}

	// Public only views

	public static class ForPublic {
	}

	public static class DiseaseAnnotationForPublic extends ForPublic {
	}

	public static class BulkLoadFileHistoryView extends FieldsOnly {
	}

	// Document views (public site). Every document view's name must end in "Document", and no other view's may:
	// FilterPrivateData filters out non-public items only under views named that way.

	// Views for search results
	public static class DiseaseSearchResultDocument { }
	public static class GeneSearchResultDocument { }
	public static class GOSearchResultDocument { }
	public static class HTPDatasetSearchResultDocument { }
	public static class ModelSearchResultDocument { }

	// Views for summary pages
	public static class DiseaseSummaryDocument { }
	public static class GeneSummaryDocument { }
	public static class AlleleSummaryDocument { }
	public static class AccessionSummaryDocument { }
	public static class VariantSummaryDocument { }
	public static class VariantSearchResultDocument { }
	public static class SequenceSummaryDocument { }
	public static class GeneCacheDocument { }

	// View for Table Documents
	public static class GeneToGeneOrthologyDocument { }
	public static class GeneExpressionDocument { }
	public static class ModelDocument { }
	public static class TransgenicAllelesDocument { }

	public static Class<?> viewLookup(String name) {
		for (Class<?> innerClass : CurationView.class.getDeclaredClasses()) {
			if (innerClass.getSimpleName().equals(name)) {
				return innerClass;
			}
		}
		return ForPublic.class;
	}


}
