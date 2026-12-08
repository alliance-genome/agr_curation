import { getRefString } from '../../../utils/utils';
import { Tooltip } from 'primereact/tooltip';
import { FormattingHtml } from '../../FormattingHtml';

export const SingleReferenceTemplate = ({ singleReference }) => {
	if (!singleReference) return null;

	const targetClass = `a${crypto.randomUUID()}`;

	let refString = getRefString(singleReference);

	return (
		<>
			<FormattingHtml className={`overflow-hidden text-overflow-ellipsis ${targetClass}`} html={refString} />
			<Tooltip target={`.${targetClass}`} mouseTrack position="bottom">
				<FormattingHtml html={refString} />
			</Tooltip>
		</>
	);
};
