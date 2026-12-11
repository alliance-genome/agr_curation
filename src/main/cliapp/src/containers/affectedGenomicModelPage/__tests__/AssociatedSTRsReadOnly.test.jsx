import React from 'react';
import { render, screen, within } from '@testing-library/react';
import { AssociatedSTRsReadOnlyDialog } from '../associatedSTRs/AssociatedSTRsReadOnlyDialog';
import { strAssociationText } from '../utils';

const association = {
	id: 11,
	relation: { name: 'contains' },
	agmSequenceTargetingReagentAssociationObject: {
		id: 21,
		name: 'morpholino-1',
		primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1',
	},
	internal: true,
	obsolete: false,
	createdBy: { uniqueId: 'creator@example.org' },
	dateCreated: '2026-01-02T03:04:05Z',
	updatedBy: { uniqueId: 'updater@example.org' },
	dateUpdated: '2026-02-03T04:05:06Z',
};

const renderDialog = (data) =>
	render(<AssociatedSTRsReadOnlyDialog originalAssociatedSTRsData={data} setOriginalAssociatedSTRsData={() => {}} />);

describe('strAssociationText', () => {
	it('gives the relation, then the STR name and identifier', () => {
		expect(strAssociationText(association)).toBe('contains morpholino-1 (ZFIN:ZDB-MRPHLNO-1)');
	});

	it('leaves out a missing relation', () => {
		expect(strAssociationText({ ...association, relation: null })).toBe('morpholino-1 (ZFIN:ZDB-MRPHLNO-1)');
	});

	it('gives the identifier alone for an STR without a name', () => {
		const unnamed = {
			...association,
			agmSequenceTargetingReagentAssociationObject: { primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1' },
		};
		expect(strAssociationText(unnamed)).toBe('contains ZFIN:ZDB-MRPHLNO-1');
	});
});

describe('<AssociatedSTRsReadOnlyDialog />', () => {
	it('shows every field of each association', () => {
		renderDialog({ originalAssociatedSTRs: [association], dialog: true, isInEdit: false });

		const headers = screen.getAllByRole('columnheader').map((header) => header.textContent);
		expect(headers).toEqual([
			'Relation',
			'STR',
			'Internal',
			'Obsolete',
			'Created By',
			'Date Created',
			'Updated By',
			'Date Updated',
		]);

		const cells = within(screen.getAllByRole('row')[1])
			.getAllByRole('cell')
			.map((cell) => cell.textContent);
		expect(cells).toEqual([
			'contains',
			'morpholino-1 (ZFIN:ZDB-MRPHLNO-1)',
			'true',
			'false',
			'creator@example.org',
			'2026-01-02T03:04:05Z',
			'updater@example.org',
			'2026-02-03T04:05:06Z',
		]);
	});

	it('stays closed when opened from the row editor', () => {
		renderDialog({ originalAssociatedSTRs: [association], dialog: true, isInEdit: true });

		expect(screen.queryByText('Associated STRs')).not.toBeInTheDocument();
	});
});
