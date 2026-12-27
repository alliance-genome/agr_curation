import { AutocompleteSingleTableEditor } from '../base/AutocompleteSingleTableEditor';
import { geneLabel, targetedGeneSearchConfig } from './utils';

/**
 * Autocomplete over genes for an STR's targeted gene, with its validation message. A picked gene shows its symbol and
 * identifier; text typed but not picked is kept as `primaryExternalId` and shown as typed.
 *
 * @param {Object} props
 * @param {Object} props.editorOptions - PrimeReact column editor options
 * @returns {JSX.Element}
 */
export const TargetedGeneTableEditor = ({ editorOptions }) => (
	<AutocompleteSingleTableEditor
		editorOptions={editorOptions}
		field="sequenceTargetingReagentGeneAssociationObject"
		subField="primaryExternalId"
		toDisplay={(gene) => (gene?.id ? geneLabel(gene) : gene?.primaryExternalId ?? '')}
		{...targetedGeneSearchConfig}
	/>
);
