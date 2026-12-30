import { SequenceTargetingReagentService } from '../SequenceTargetingReagentService';

const { deleteEntity } = vi.hoisted(() => ({ deleteEntity: vi.fn() }));

vi.mock('../DeletionService', () => ({
	DeletionService: class {
		delete = deleteEntity;
	},
}));

describe('SequenceTargetingReagentService deletion', () => {
	it.each([
		['its curie', { id: 7, curie: 'AGRKB:112000000000007', primaryExternalId: 'ZFIN:1' }, 'AGRKB:112000000000007'],
		['another identifier when it has no curie', { id: 7, primaryExternalId: 'ZFIN:1' }, 'ZFIN:1'],
		['its database id when it has no identifier', { id: 7 }, '7'],
	])('deletes an STR by %s', async (_, str, identifier) => {
		deleteEntity.mockResolvedValue({ isSuccess: true, isError: false });

		await new SequenceTargetingReagentService().deleteSequenceTargetingReagent(str);

		expect(deleteEntity).toHaveBeenLastCalledWith('sqtr', identifier);
	});
});
