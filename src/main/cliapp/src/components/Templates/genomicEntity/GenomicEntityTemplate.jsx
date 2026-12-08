import { Link } from 'react-router-dom';
import { Tooltip } from 'primereact/tooltip';
import {
	encodeIdentifier,
	getDetailIdentifier,
	getGenomicEntityName,
	getGenomicEntityText,
	getIdentifier,
	labelWithIdentifier,
} from '../../../utils/utils';
import { FormattingHtml } from '../../FormattingHtml';

export const GenomicEntityTemplate = ({ genomicEntity, detailPage }) => {
	if (!genomicEntity) return null;

	const targetClass = `a${crypto.randomUUID()}`;
	const subjectText = getGenomicEntityText(genomicEntity);
	const identifier = getIdentifier(genomicEntity);
	const subjectName = getGenomicEntityName(genomicEntity);

	const tooltipContent = (
		<>
			<div>Identifier: {identifier}</div>
			{subjectName && (
				<div>
					Name: <FormattingHtml as="span" html={subjectName} />
				</div>
			)}
		</>
	);

	const withDetailPageLink = (content) => {
		const detailIdentifier = getDetailIdentifier(genomicEntity);
		if (!detailPage || !detailIdentifier) return content;
		return (
			<Link to={`/${detailPage.toLowerCase()}/${encodeIdentifier(detailIdentifier)}`} target="_blank">
				{content}
			</Link>
		);
	};

	if (!subjectText)
		return (
			<>
				{withDetailPageLink(<div className="overflow-hidden text-overflow-ellipsis">{identifier}</div>)}
				<Tooltip target={`.${targetClass}`} mouseTrack position="bottom">
					{tooltipContent}
				</Tooltip>
			</>
		);

	return (
		<>
			{withDetailPageLink(
				<FormattingHtml
					className={`overflow-hidden text-overflow-ellipsis ${targetClass}`}
					html={labelWithIdentifier(subjectText, identifier)}
				/>
			)}
			<Tooltip target={`.${targetClass}`} mouseTrack position="bottom">
				{tooltipContent}
			</Tooltip>
		</>
	);
};
