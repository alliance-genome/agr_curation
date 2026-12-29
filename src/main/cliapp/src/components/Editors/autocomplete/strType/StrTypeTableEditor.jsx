import { AutocompleteSingleTableEditor } from '../base/AutocompleteSingleTableEditor';
import { strTypeSearchConfig } from './utils';

/**
 * A table cell's STR Type: an SO term autosuggest, which can be emptied.
 *
 * @param {Object} props
 * @param {Object} props.editorOptions - PrimeReact column editor options
 * @returns {JSX.Element}
 */
export const StrTypeTableEditor = ({ editorOptions }) => (
	<AutocompleteSingleTableEditor editorOptions={editorOptions} field="strType" {...strTypeSearchConfig} />
);
