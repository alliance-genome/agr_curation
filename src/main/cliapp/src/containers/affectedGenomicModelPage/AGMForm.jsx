import { TaxonDetailPageEditor } from '../../components/Editors/autocomplete/taxon/TaxonDetailPageEditor';
import { ControlledVocabularyDetailPageEditor } from '../../components/Editors/dropdown/vocabulary/ControlledVocabularyDetailPageEditor';
import { BooleanDetailPageEditor } from '../../components/Editors/dropdown/boolean/BooleanDetailPageEditor';
import { IdentifierDetailPageTemplate } from '../../components/Templates/IdentifierDetailPageTemplate';
import { DataProviderDetailPageTemplate } from '../../components/Templates/DataProviderDetailPageTemplate';
import { DateDetailPageTemplate } from '../../components/Templates/DateDetailPageTemplate';
import { UserDetailPageTemplate } from '../../components/Templates/UserDetailPageTemplate';
import { CrossReferencesTemplate } from '../../components/Templates/CrossReferencesTemplate';
import { DetailPageFieldWrapper } from '../../components/DetailPageFieldWrapper';
import { NameSlotAnnotationForm } from '../../components/nameSlotAnnotations/NameSlotAnnotationForm';
import { SynonymsForm } from '../../components/synonyms/SynonymsForm';
import { SecondaryIdsForm } from '../../components/secondaryIds/SecondaryIdsForm';
import { AssociatedSTRsTemplate } from './associatedSTRs/AssociatedSTRsTemplate';
import { FormSection } from '../../components/FormFieldVisibility';
import { DETAIL_FIELD_LAYOUT } from '../../components/Editors/fields/fieldLayouts';

// Every section on the page, in display order.
export const AGM_DETAIL_TOGGLEABLE_FIELDS = [
	'Curie',
	'Primary External ID',
	'MOD Internal ID',
	'Name',
	'Synonyms',
	'Secondary IDs',
	'Sub Type',
	'Taxon',
	'Data Provider',
	'Cross References',
	'Associated STRs',
	'Updated By',
	'Date Updated',
	'Created By',
	'Date Created',
	'Internal',
	'Obsolete',
];

// The sections create mode does not render, so its menu does not offer them. Cross References and
// Associated STRs have no editor here or on the table, so a brand new AGM - which can't yet have
// either - has nothing to show there. A curator-created AGM has no MOD of record, so it has
// neither a Primary External ID nor a MOD Internal ID - AffectedGenomicModelValidator opts out of
// requiring either (same as Allele), and the AGRKB curie minted on create is its identifier instead.
const FIELDS_OMITTED_ON_CREATE = [
	'Curie',
	'Primary External ID',
	'MOD Internal ID',
	'Cross References',
	'Associated STRs',
	'Updated By',
	'Date Updated',
	'Created By',
	'Date Created',
];

// The fields the API will not accept as empty on create. These carry the required marker in
// create mode, and the create form does not let a curator hide them.
const FIELDS_REQUIRED_ON_CREATE = ['Sub Type', 'Taxon'];

export const AGM_CREATE_TOGGLEABLE_FIELDS = AGM_DETAIL_TOGGLEABLE_FIELDS.filter(
	(field) => !FIELDS_OMITTED_ON_CREATE.includes(field) && !FIELDS_REQUIRED_ON_CREATE.includes(field)
);

/**
 * The AGM field sections, in display order. The Synonyms and Secondary IDs sections read their rows from the
 * page's SubResourcesProvider.
 *
 * @param {Object} props
 * @param {Object} props.state - AGM reducer state
 * @param {Function} props.dispatch - AGM reducer dispatch
 * @param {(field: string) => boolean} props.isVisible - whether a named section renders
 * @param {Set<string>} [props.pendingFields] - the single-value fields and name to mark as having pending edits
 * @param {'detail'|'create'} [props.mode] - 'create' drops the fields the server assigns
 */
export const AGMForm = ({ state, dispatch, isVisible, pendingFields, mode = 'detail' }) => {
	const isCreate = mode === 'create';
	// An autosuggest hands back the picked term, `{curie}` holding typed text so the field shows it and
	// the API can reject it, or null once emptied, which is held as no value.
	const onOntologyTermValueChange = (field) => (value) => {
		dispatch({ type: 'EDIT', field, value: value ?? undefined });
	};

	const onFieldValueChange = (field) => (value) => {
		dispatch({ type: 'EDIT', field, value });
	};

	return (
		<form className="mt-8">
			<FormSection isVisible={!isCreate && isVisible('Curie')}>
				<IdentifierDetailPageTemplate identifier={state.agm?.curie} label="Curie" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>

			<FormSection isVisible={!isCreate && isVisible('Primary External ID')}>
				<IdentifierDetailPageTemplate
					identifier={state.agm?.primaryExternalId}
					label="Primary External ID"
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>

			<FormSection isVisible={!isCreate && isVisible('MOD Internal ID')}>
				<IdentifierDetailPageTemplate
					identifier={state.agm?.modInternalId}
					label="MOD Internal ID"
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>

			<FormSection isVisible={isVisible('Name')}>
				<NameSlotAnnotationForm
					name={state.agm?.agmFullName}
					entityState={state.entityStates.agmFullName}
					dispatch={dispatch}
					entityType="agmFullName"
					tableName="Name"
					addLabel="Add Full Name"
					isPending={pendingFields?.has('agmFullName')}
				/>
			</FormSection>

			<FormSection isVisible={isVisible('Synonyms')}>
				<SynonymsForm type="agmSynonyms" labelColumnSize={DETAIL_FIELD_LAYOUT.labelColumnSize} mode={mode} />
			</FormSection>

			<FormSection isVisible={isVisible('Secondary IDs')}>
				<SecondaryIdsForm type="agmSecondaryIds" mode={mode} />
			</FormSection>

			<FormSection isVisible={isVisible('Sub Type')}>
				<ControlledVocabularyDetailPageEditor
					value={state.agm?.subtype}
					name="subtype"
					label="Sub Type"
					vocabularyLabel="agm_subtype"
					required={isCreate}
					isPending={pendingFields?.has('subtype')}
					onChange={onFieldValueChange('subtype')}
					{...DETAIL_FIELD_LAYOUT}
					errorMessages={state.errorMessages}
				/>
			</FormSection>

			<FormSection isVisible={isVisible('Taxon')}>
				<TaxonDetailPageEditor
					taxon={state.agm?.taxon}
					required={isCreate}
					isPending={pendingFields?.has('taxon')}
					onChange={onOntologyTermValueChange('taxon')}
					{...DETAIL_FIELD_LAYOUT}
					errorMessages={state.errorMessages}
				/>
			</FormSection>

			<FormSection isVisible={isVisible('Data Provider')}>
				<DataProviderDetailPageTemplate dataProvider={state.agm?.dataProvider?.abbreviation} {...DETAIL_FIELD_LAYOUT} />
			</FormSection>

			{/* Read only: the curation system has no cross reference editor, here or on the table. */}
			<FormSection isVisible={!isCreate && isVisible('Cross References')}>
				<DetailPageFieldWrapper
					{...DETAIL_FIELD_LAYOUT}
					fieldName="Cross References"
					formField={<CrossReferencesTemplate list={state.agm?.crossReferences} />}
					showAdditionalData={false}
				/>
			</FormSection>

			{/* Read only: STR associations are system-managed, with no editor here or on the table. */}
			<FormSection isVisible={!isCreate && isVisible('Associated STRs')}>
				<DetailPageFieldWrapper
					{...DETAIL_FIELD_LAYOUT}
					fieldName="Associated STRs"
					formField={<AssociatedSTRsTemplate list={state.agm?.agmSequenceTargetingReagentAssociations} />}
					showAdditionalData={false}
				/>
			</FormSection>

			<FormSection isVisible={!isCreate && isVisible('Updated By')}>
				<UserDetailPageTemplate user={state.agm?.updatedBy?.uniqueId} fieldName="Updated By" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>

			<FormSection isVisible={!isCreate && isVisible('Date Updated')}>
				<DateDetailPageTemplate date={state.agm?.dateUpdated} fieldName="Date Updated" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>

			<FormSection isVisible={!isCreate && isVisible('Created By')}>
				<UserDetailPageTemplate user={state.agm?.createdBy?.uniqueId} fieldName="Created By" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>

			<FormSection isVisible={!isCreate && isVisible('Date Created')}>
				<DateDetailPageTemplate date={state.agm?.dateCreated} fieldName="Date Created" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>

			<FormSection isVisible={isVisible('Internal')}>
				<BooleanDetailPageEditor
					value={state.agm?.internal}
					name={'internal'}
					label={'Internal'}
					isPending={pendingFields?.has('internal')}
					onChange={onFieldValueChange('internal')}
					{...DETAIL_FIELD_LAYOUT}
					errorMessages={state.errorMessages}
				/>
			</FormSection>

			<FormSection isVisible={isVisible('Obsolete')}>
				<BooleanDetailPageEditor
					value={state.agm?.obsolete}
					name={'obsolete'}
					label={'Obsolete'}
					isPending={pendingFields?.has('obsolete')}
					onChange={onFieldValueChange('obsolete')}
					{...DETAIL_FIELD_LAYOUT}
					errorMessages={state.errorMessages}
				/>
			</FormSection>
		</form>
	);
};
