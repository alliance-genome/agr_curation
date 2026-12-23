/**
 * The clone icon: a copy icon with a small plus sign to its right. Pass it as a PrimeReact `Button` `icon`, which
 * calls it with the button's icon props.
 *
 * @param {Object} options
 * @param {Object} [options.iconProps] - the props the button gives its icon, including its `className`
 * @returns {JSX.Element}
 */
export const CloneIcon = ({ iconProps } = {}) => (
	<span className={`${iconProps?.className ?? ''} inline-flex align-items-center`}>
		<i className="pi pi-copy" />
		<i className="pi pi-plus ml-1 text-xs" />
	</span>
);
