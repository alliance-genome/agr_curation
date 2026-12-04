import { sanitizeFormattingHtml } from '../utils/utils';

/**
 * Renders text as HTML through `sanitizeFormattingHtml`, keeping only its formatting tags and http(s) links; any other
 * markup shows as text.
 * Props other than `html` and `as`, including `ref`, are passed to the element.
 *
 * @param {Object} props
 * @param {string} [props.html] - the text, possibly containing formatting tags
 * @param {string} [props.as] - the element to render, `div` by default
 */
export const FormattingHtml = ({ html, as: Tag = 'div', ...elementProps }) => (
	<Tag {...elementProps} dangerouslySetInnerHTML={{ __html: sanitizeFormattingHtml(html) }} />
);
