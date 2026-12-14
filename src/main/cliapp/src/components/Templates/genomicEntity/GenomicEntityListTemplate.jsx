import { ListTableCell } from '../../ListTableCell';
import { getGenomicEntityText, getIdentifier, labelWithIdentifier } from '../../../utils/utils';
import { FormattingHtml } from '../../FormattingHtml';
import { Tooltip } from 'primereact/tooltip';

export const GenomicEntityListTemplate = ({ genomicEntities }) => {
	if (!genomicEntities || genomicEntities.length === 0) return null;

	const targetClass = `a${crypto.randomUUID()}`;

	const genomicEntityStrings = genomicEntities.map((genomicEntity) =>
		labelWithIdentifier(getGenomicEntityText(genomicEntity), getIdentifier(genomicEntity))
	);

	const sortedGenomicEntityStrings = genomicEntityStrings.sort();

	const listTemplate = (genomicEntityString) => {
		return <FormattingHtml className="overflow-hidden text-overflow-ellipsis" html={genomicEntityString} />;
	};

	return (
		<>
			<div className={`-my-2 p-1 ${targetClass}`}>
				<ListTableCell template={listTemplate} listData={sortedGenomicEntityStrings} />
			</div>
			<Tooltip target={`.${targetClass}`} mouseTrack position="bottom">
				<ListTableCell template={listTemplate} listData={sortedGenomicEntityStrings} />
			</Tooltip>
		</>
	);
};
