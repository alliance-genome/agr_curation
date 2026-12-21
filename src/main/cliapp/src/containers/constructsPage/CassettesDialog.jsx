import React from 'react';
import { Dialog } from 'primereact/dialog';
import { ConstructCassettesTable } from './cassettes/ConstructCassettesTable';

// The cassettes of one construct, one row per construct cassette association.
export const CassettesDialog = ({ originalCassettesData, setOriginalCassettesData }) => {
	const { originalCassettes, dialog, isInEdit } = originalCassettesData;

	const hideDialog = () => {
		setOriginalCassettesData((originalCassettesData) => ({
			...originalCassettesData,
			dialog: false,
		}));
	};

	return (
		<Dialog visible={dialog && !isInEdit} className="w-11" modal onHide={hideDialog} closable={true}>
			<h3>Cassettes</h3>
			<ConstructCassettesTable associations={originalCassettes} />
		</Dialog>
	);
};
