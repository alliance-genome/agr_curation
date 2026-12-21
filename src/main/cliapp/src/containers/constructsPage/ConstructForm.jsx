import { FormSection } from '../../components/FormFieldVisibility';
import { BooleanDetailPageEditor } from '../../components/Editors/dropdown/boolean/BooleanDetailPageEditor';
import { IdentifierDetailPageTemplate } from '../../components/Templates/IdentifierDetailPageTemplate';
import { DataProviderDetailPageTemplate } from '../../components/Templates/DataProviderDetailPageTemplate';
import { DateDetailPageTemplate } from '../../components/Templates/DateDetailPageTemplate';
import { UserDetailPageTemplate } from '../../components/Templates/UserDetailPageTemplate';
import { NameSlotAnnotationForm } from '../../components/nameSlotAnnotations/NameSlotAnnotationForm';
import { SynonymsForm } from '../../components/synonyms/SynonymsForm';
import { SecondaryIdsForm } from '../../components/secondaryIds/SecondaryIdsForm';
import { RelatedNotesForm } from '../../components/relatedNotes/RelatedNotesForm';
import { ReferencesForm } from '../allelesPage/referencesTable/ReferencesForm';
import { CassettesForm } from './cassettes/CassettesForm';
import { DETAIL_FIELD_LAYOUT } from '../../components/Editors/fields/fieldLayouts';

// The fields of the create page, in display order (SCRUM-6387): those a curator enters, without the ids, data
// provider and audit fields the API sets, and without the symbol, which every construct needs and so is never hidden
export const CONSTRUCT_CREATE_TOGGLEABLE_FIELDS = [
	'Name',
	'Synonyms',
	'Secondary IDs',
	'Cassettes',
	'Related Notes',
	'References',
	'Placeholder',
	'Internal',
];

const showsEveryField = () => true;

/**
 * The construct form's sections, in display order: on the detail page, and, without the fields the API sets, on the
 * create page (SCRUM-6387).
 *
 * @param {Object} props
 * @param {Object} props.state - useConstructReducer state
 * @param {Function} props.dispatch - useConstructReducer dispatch
 * @param {Set<string>} [props.pendingFields] - the single-value fields and single-object sections to mark as
 *   having pending edits
 * @param {(field: string) => boolean} [props.isVisible] - whether a named section renders
 * @param {'detail'|'create'} [props.mode] - 'create' drops the fields the server assigns and marks the symbol required
 */
export const ConstructForm = ({ state, dispatch, pendingFields, isVisible = showsEveryField, mode = 'detail' }) => {
	const construct = state.construct;
	const isCreate = mode === 'create';
	const edit = (field) => (value) => dispatch({ type: 'EDIT', field, value });

	const nameSection = (entityType, props) => (
		<NameSlotAnnotationForm
			name={construct?.[entityType]}
			entityState={state.entityStates[entityType]}
			dispatch={dispatch}
			entityType={entityType}
			isPending={pendingFields?.has(entityType)}
			{...props}
		/>
	);

	const booleanSection = (field, label) => (
		<BooleanDetailPageEditor
			value={construct?.[field]}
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
			<FormSection isVisible={!isCreate}>
				<IdentifierDetailPageTemplate identifier={construct?.curie} label="Curie" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<IdentifierDetailPageTemplate
					identifier={construct?.primaryExternalId}
					label="Primary External ID"
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<IdentifierDetailPageTemplate
					identifier={construct?.modInternalId}
					label="MOD Internal ID"
					{...DETAIL_FIELD_LAYOUT}
				/>
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<IdentifierDetailPageTemplate identifier={construct?.uniqueId} label="Unique ID" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isVisible('Symbol')}>
				{nameSection('constructSymbol', {
					isSymbol: true,
					tableName: 'Symbol',
					showAddButton: false,
					required: isCreate,
				})}
			</FormSection>
			<FormSection isVisible={isVisible('Name')}>
				{nameSection('constructFullName', { tableName: 'Name', addLabel: 'Add Name' })}
			</FormSection>
			<FormSection isVisible={isVisible('Synonyms')}>
				<SynonymsForm type="constructSynonyms" mode={mode} />
			</FormSection>
			<FormSection isVisible={isVisible('Secondary IDs')}>
				<SecondaryIdsForm type="secondaryIdentifiers" plainIds mode={mode} />
			</FormSection>
			<FormSection isVisible={isVisible('Cassettes')}>
				<CassettesForm mode={mode} />
			</FormSection>
			<FormSection isVisible={isVisible('Related Notes')}>
				<RelatedNotesForm type="relatedNotes" noteTypeVocabType="construct_note_type" mode={mode} />
			</FormSection>
			<FormSection isVisible={isVisible('References')}>
				<ReferencesForm mode={mode} />
			</FormSection>
			<FormSection isVisible={isVisible('Placeholder')}>{booleanSection('placeholder', 'Placeholder')}</FormSection>
			<FormSection isVisible={!isCreate}>
				<DataProviderDetailPageTemplate dataProvider={construct?.dataProvider?.abbreviation} {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<UserDetailPageTemplate user={construct?.createdBy?.uniqueId} fieldName="Created By" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<DateDetailPageTemplate date={construct?.dateCreated} fieldName="Date Created" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<UserDetailPageTemplate user={construct?.updatedBy?.uniqueId} fieldName="Updated By" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={!isCreate}>
				<DateDetailPageTemplate date={construct?.dateUpdated} fieldName="Date Updated" {...DETAIL_FIELD_LAYOUT} />
			</FormSection>
			<FormSection isVisible={isVisible('Internal')}>{booleanSection('internal', 'Internal')}</FormSection>
			<FormSection isVisible={!isCreate}>{booleanSection('obsolete', 'Obsolete')}</FormSection>
		</form>
	);
};
