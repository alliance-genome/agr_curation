import { FormField } from '../../components/Editors/fields/FormField';
import { TextInput } from '../../components/Editors/widgets/TextInput';
import { StrTypeDetailPageEditor } from '../../components/Editors/autocomplete/strType/StrTypeDetailPageEditor';
import { TaxonDetailPageEditor } from '../../components/Editors/autocomplete/taxon/TaxonDetailPageEditor';
import { BooleanDetailPageEditor } from '../../components/Editors/dropdown/boolean/BooleanDetailPageEditor';
import { IdentifierDetailPageTemplate } from '../../components/Templates/IdentifierDetailPageTemplate';
import { DataProviderDetailPageTemplate } from '../../components/Templates/DataProviderDetailPageTemplate';
import { DateDetailPageTemplate } from '../../components/Templates/DateDetailPageTemplate';
import { UserDetailPageTemplate } from '../../components/Templates/UserDetailPageTemplate';
import { FormSection } from '../../components/FormFieldVisibility';
import { SynonymsForm } from '../../components/synonyms/SynonymsForm';
import { SecondaryIdsForm } from '../../components/secondaryIds/SecondaryIdsForm';
import { CrossReferencesForm } from '../../components/crossReferences/CrossReferencesForm';
import { RelatedNotesForm } from '../../components/relatedNotes/RelatedNotesForm';
import { ReferencesForm } from '../../components/references/ReferencesForm';
import { DETAIL_FIELD_LAYOUT } from '../../components/Editors/fields/fieldLayouts';
import { termFrom } from '../../utils/utils';
import { TargetedGenesForm } from './targetedGenes/TargetedGenesForm';

// Every section on the detail page, in display order.
export const STR_DETAIL_TOGGLEABLE_FIELDS = [
	'Curie',
	'Primary External ID',
	'MOD Internal ID',
	'Name',
	'STR Type',
	'Synonyms',
	'Secondary IDs',
	'Cross References',
	'Taxon',
	'Targeted Genes',
	'Related Notes',
	'References',
	'Data Provider',
	'Updated By',
	'Date Updated',
	'Created By',
	'Date Created',
	'Internal',
	'Obsolete',
];

// The sections create mode does not render, so its menu does not offer them.
const FIELDS_OMITTED_ON_CREATE = [
	'Curie',
	'Primary External ID',
	'MOD Internal ID',
	'Data Provider',
	'Updated By',
	'Date Updated',
	'Created By',
	'Date Created',
	'Obsolete',
];

// The fields the API does not accept as empty, which the create form does not let a curator hide.
const REQUIRED_FIELDS = ['Name', 'Taxon'];

// The sections a curator can hide on the create page, in display order.
export const STR_CREATE_TOGGLEABLE_FIELDS = STR_DETAIL_TOGGLEABLE_FIELDS.filter(
	(field) => !FIELDS_OMITTED_ON_CREATE.includes(field) && !REQUIRED_FIELDS.includes(field)
);

/**
 * The STR form's sections, in display order. Name, STR type, taxon, internal and obsolete are saved with the STR; each
 * list is saved through its own sub-resource, read from the page's `SubResourcesProvider`.
 *
 * @param {Object} props
 * @param {Object} props.state - useSequenceTargetingReagentReducer state
 * @param {Function} props.dispatch - useSequenceTargetingReagentReducer dispatch
 * @param {(field: string) => boolean} props.isVisible - whether a named section renders
 * @param {Set<string>} [props.pendingFields] - the single-value fields to mark as having pending edits
 * @param {'detail'|'create'} [props.mode='detail'] - 'create' leaves out the fields the server assigns, and Obsolete
 */
export const SequenceTargetingReagentForm = ({ state, dispatch, isVisible, pendingFields, mode = 'detail' }) => {
	const str = state.sequenceTargetingReagent;
	const isShown = (field) => isVisible(field) && !(mode === 'create' && FIELDS_OMITTED_ON_CREATE.includes(field));
	const edit = (field) => (value) => dispatch({ type: 'EDIT', field, value });

	const booleanSection = (field, label) => (
		<BooleanDetailPageEditor
			value={str?.[field]}
			name={field}
			label={label}
			isPending={pendingFields?.has(field)}
			onChange={edit(field)}
			errorMessages={state.errorMessages}
			{...DETAIL_FIELD_LAYOUT}
		/>
	);

	return (
		// Enter in a table's filters must not submit and reload the page.
		<form className="mt-8" onSubmit={(event) => event.preventDefault()}>
			<FormSection isVisible={isShown('Curie')}>
				<IdentifierDetailPageTemplate identifier={str?.curie} label="Curie" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isShown('Primary External ID')}>
				<IdentifierDetailPageTemplate
					identifier={str?.primaryExternalId}
					label="Primary External ID"
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>
			<FormSection isVisible={isShown('MOD Internal ID')}>
				<IdentifierDetailPageTemplate
					identifier={str?.modInternalId}
					label="MOD Internal ID"
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>
			<FormSection isVisible={isShown('Name')}>
				<FormField
					label="Name"
					name="name"
					value={str?.name ?? ''}
					onChange={edit('name')}
					errors={state.errorMessages}
					required
					isPending={pendingFields?.has('name')}
					{...DETAIL_FIELD_LAYOUT}
				>
					{(binding) => <TextInput {...binding} />}
				</FormField>
			</FormSection>
			<FormSection isVisible={isShown('STR Type')}>
				<StrTypeDetailPageEditor
					strType={str?.strType}
					onChange={(value) => dispatch({ type: 'EDIT', field: 'strType', value: termFrom(value) })}
					isPending={pendingFields?.has('strType')}
					errorMessages={state.errorMessages}
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>
			<FormSection isVisible={isShown('Synonyms')}>
				<SynonymsForm type="synonyms" plainSynonyms mode={mode} />
			</FormSection>
			<FormSection isVisible={isShown('Secondary IDs')}>
				<SecondaryIdsForm type="secondaryIdentifiers" plainIds mode={mode} />
			</FormSection>
			<FormSection isVisible={isShown('Cross References')}>
				<CrossReferencesForm type="crossReferences" mode={mode} />
			</FormSection>
			<FormSection isVisible={isShown('Taxon')}>
				<TaxonDetailPageEditor
					taxon={str?.taxon}
					onChange={(value) => dispatch({ type: 'EDIT', field: 'taxon', value: termFrom(value) })}
					required
					isPending={pendingFields?.has('taxon')}
					errorMessages={state.errorMessages}
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>
			<FormSection isVisible={isShown('Targeted Genes')}>
				<TargetedGenesForm mode={mode} />
			</FormSection>
			<FormSection isVisible={isShown('Related Notes')}>
				<RelatedNotesForm type="relatedNotes" noteTypeVocabType="str_note_type" mode={mode} />
			</FormSection>
			<FormSection isVisible={isShown('References')}>
				<ReferencesForm mode={mode} />
			</FormSection>
			<FormSection isVisible={isShown('Data Provider')}>
				<DataProviderDetailPageTemplate dataProvider={str?.dataProvider?.abbreviation} {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isShown('Updated By')}>
				<UserDetailPageTemplate user={str?.updatedBy?.uniqueId} fieldName="Updated By" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isShown('Date Updated')}>
				<DateDetailPageTemplate date={str?.dateUpdated} fieldName="Date Updated" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isShown('Created By')}>
				<UserDetailPageTemplate user={str?.createdBy?.uniqueId} fieldName="Created By" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isShown('Date Created')}>
				<DateDetailPageTemplate date={str?.dateCreated} fieldName="Date Created" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isShown('Internal')}>{booleanSection('internal', 'Internal')}</FormSection>
			<FormSection isVisible={isShown('Obsolete')}>{booleanSection('obsolete', 'Obsolete')}</FormSection>
		</form>
	);
};
