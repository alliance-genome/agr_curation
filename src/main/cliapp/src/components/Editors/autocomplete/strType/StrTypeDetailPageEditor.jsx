import { FormField } from '../../fields/FormField';
import { SingleAutocomplete } from '../../widgets/SingleAutocomplete';
import { strTypeSearch } from './utils';
import { OntologyTermAdditionalFieldData } from '../../../FieldData/OntologyTermAdditionalFieldData';

/**
 * A detail page's STR Type field: an SO term autosuggest, which can be emptied.
 *
 * @param {Object} props
 * @param {Object|null} [props.strType] - the STR's SO term, or `{curie}` holding text typed while no term is picked
 * @param {(value: Object|null) => void} props.onChange - called with the picked term, `{curie: <text>}` for typed
 *   text, or null when the input is emptied
 * @param {string} [props.widgetColumnSize]
 * @param {string} [props.labelColumnSize]
 * @param {string} [props.fieldDetailsColumnSize]
 * @param {Object} [props.errorMessages] - errors keyed by field, read under `strType`
 * @param {boolean} [props.isPending=false] - marks the field as having pending edits
 * @returns {JSX.Element}
 */
export const StrTypeDetailPageEditor = ({
	strType,
	onChange,
	widgetColumnSize,
	labelColumnSize,
	fieldDetailsColumnSize,
	errorMessages,
	isPending = false,
}) => (
	<FormField
		label="STR Type"
		name="strType"
		value={strType}
		onChange={onChange}
		errors={errorMessages}
		isPending={isPending}
		labelColumnSize={labelColumnSize}
		widgetColumnSize={widgetColumnSize}
		fieldDetailsColumnSize={fieldDetailsColumnSize}
		additionalDataField={<OntologyTermAdditionalFieldData curie={strType?.curie} name={strType?.name} />}
	>
		{(binding) => <SingleAutocomplete {...binding} search={strTypeSearch} />}
	</FormField>
);
