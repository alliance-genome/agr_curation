import { Tooltip } from 'primereact/tooltip';
import { FormattingHtml } from '../FormattingHtml';
import './styles.scss';

export const StringTemplate = ({ string }) => {
	const targetClass = `a${crypto.randomUUID()}`;
	if (!string) return null;
	return (
		<>
			<FormattingHtml className={`overflow-hidden text-overflow-ellipsis ${targetClass}`} html={string} />
			<Tooltip target={`.${targetClass}`} className="tooltip" mouseTrack position="bottom">
				<FormattingHtml html={string} />
			</Tooltip>
		</>
	);
};
