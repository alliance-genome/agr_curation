import { useState } from 'react';
import { AddButton } from '../../../components/Actions/AddButton';
import { isPickedReference } from '../../../components/Editors/autocomplete/references/utils';
import { addDataKey, generateCrossRefSearchField } from '../utils';
import { SingleReferenceDetailPageEditor } from '../../../components/Editors/autocomplete/references/SingleReferenceDetailPageEditor';
import { Splitter, SplitterPanel } from 'primereact/splitter';
import { SingleReferenceAdditionalFieldData } from '../../../components/FieldData/SingleReferenceAdditionalFieldData';

export const NewReferenceField = ({ state, dispatch }) => {
	const [reference, setReference] = useState(null);

	const createNewReferenceHandler = (event) => {
		event.preventDefault();

		if (!isPickedReference(reference)) {
			dispatch({
				type: 'UPDATE_TABLE_ERROR_MESSAGES',
				entityType: 'references',
				errorMessages: {
					references: 'Must select reference from dropdown',
				},
			});

			return;
		}

		const newReference = {
			...reference,
			shortCitation: reference.short_citation,
			crossReferencesFilter: generateCrossRefSearchField(reference),
		};

		addDataKey(newReference);

		dispatch({
			type: 'ADD_ROW',
			row: newReference,
			entityType: 'references',
		});
		setReference(null);
		dispatch({
			type: 'UPDATE_TABLE_ERROR_MESSAGES',
			entityType: 'references',
			errorMessages: {},
		});
	};

	const referencesOnChangeHandler = (value) => {
		setReference(value);
	};

	return (
		<Splitter gutterSize="0" className="border-none surface-ground">
			<SplitterPanel size={20}>
				<SingleReferenceDetailPageEditor
					reference={reference}
					onChange={referencesOnChangeHandler}
					errorMessages={state.entityStates.references.errorMessages}
				/>
			</SplitterPanel>
			<SplitterPanel size={20}>
				<AddButton label="Add Reference" onClick={createNewReferenceHandler} className="w-6" />
			</SplitterPanel>
			<SplitterPanel size={60}>
				<SingleReferenceAdditionalFieldData fieldData={reference} />
			</SplitterPanel>
		</Splitter>
	);
};
