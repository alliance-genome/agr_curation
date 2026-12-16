import { fireEvent, render } from '@testing-library/react';
import { strSearchConfig } from '../sequenceTargetingReagent/utils';
import { EditorTooltip } from '../../widgets/EditorTooltip';

vi.mock('primereact/tooltip', () => ({ Tooltip: ({ children }) => <div>{children}</div> }));

const str = {
	id: 21,
	name: 'MO1-bmpr1ab',
	primaryExternalId: 'ZFIN:ZDB-MRPHLNO-090609-2',
	synonyms: ['bmpr1ab-MO1', 'unrelated synonym'],
};

describe('strSearchConfig', () => {
	it('shows each suggestion by its name and identifier', () => {
		const { container } = render(strSearchConfig.valueDisplay(str, vi.fn(), { current: { show: vi.fn() } }, 'MO1'));

		expect(container).toHaveTextContent('MO1-bmpr1ab (ZFIN:ZDB-MRPHLNO-090609-2)');
	});

	it('hands the hovered suggestion to the editor tooltip and opens it', () => {
		const setHoverItem = vi.fn();
		const show = vi.fn();
		const { getByText } = render(strSearchConfig.valueDisplay(str, setHoverItem, { current: { show } }, 'bmpr1ab-MO'));

		fireEvent.mouseOver(getByText('MO1-bmpr1ab (ZFIN:ZDB-MRPHLNO-090609-2)'));

		expect(show).toHaveBeenCalled();
		expect(setHoverItem).toHaveBeenCalledWith(
			expect.objectContaining({ name: 'MO1-bmpr1ab', synonyms: ['bmpr1ab-MO1'] })
		);
	});

	it('shows the hovered STR in the editor tooltip with its name and only the synonyms matching the query', () => {
		const setHoverItem = vi.fn();
		const { getByText } = render(
			strSearchConfig.valueDisplay(str, setHoverItem, { current: { show: vi.fn() } }, 'bmpr1ab-MO')
		);
		fireEvent.mouseOver(getByText('MO1-bmpr1ab (ZFIN:ZDB-MRPHLNO-090609-2)'));

		const { container } = render(<EditorTooltip op={null} autocompleteHoverItem={setHoverItem.mock.calls[0][0]} />);

		expect(container).toHaveTextContent('Name: MO1-bmpr1ab');
		expect(container).toHaveTextContent('Synonym: bmpr1ab-MO1');
		expect(container).toHaveTextContent('ZFIN:ZDB-MRPHLNO-090609-2');
		expect(container).not.toHaveTextContent('unrelated synonym');
	});
});
