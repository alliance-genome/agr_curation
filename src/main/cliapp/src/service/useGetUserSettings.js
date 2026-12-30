import { useQuery, useMutation } from '@tanstack/react-query';
import { useState, useEffect } from 'react';
import { PersonSettingsService } from './PersonSettingsService';
import { removeInvalidFilters, removeInvalidSorts } from '../utils/utils';

// Drops saved columns the table no longer has. Settings without a column list, such as the load history's, are kept.
const removeOldColumns = (settings, currentColumnNames) => {
	if (!currentColumnNames) return;
	const isCurrent = (columnName) => currentColumnNames.includes(columnName);
	settings.orderedColumnNames = settings.orderedColumnNames?.filter(isCurrent);
	settings.selectedColumnNames = settings.selectedColumnNames?.filter(isCurrent);
};

/**
 * Reads and saves one of the user's settings, on the server and in local storage. Until the server answers, it returns
 * the settings in local storage, or the default.
 *
 * Saved table settings are brought up to date with the table's current columns: filters, sorts and columns that no
 * longer exist are removed, columns the user has no settings for are added at the end, and the list of all columns and
 * their default widths always comes from the default, never from the saved settings.
 *
 * @param {string} key The name the settings are saved under.
 * @param {object} defaultValue The settings for a user who has none saved.
 * @param {boolean} [isTable] Whether these are the settings of a table. Others are returned as saved.
 * @returns {{ settings: object, isLoaded: boolean, mutate: function(object): void }} The settings, whether the server has
 *   answered (the settings then hold its answer, or stay as they were if it had none or failed), and a function that
 *   saves new ones.
 */
export const useGetUserSettings = (key, defaultValue, isTable = true) => {
	const personSettingsService = new PersonSettingsService();
	const [settings, setSettings] = useState(() => {
		const stickyValue = localStorage.getItem(key);
		const stickyObject = stickyValue !== null ? JSON.parse(stickyValue) : defaultValue;
		if (isTable) {
			stickyObject.filters = removeInvalidFilters(stickyObject.filters);
			stickyObject.multiSortMeta = removeInvalidSorts(stickyObject.multiSortMeta);
			stickyObject.defaultColumnNames = defaultValue.defaultColumnNames;
			stickyObject.defaultColumnWidths = defaultValue.defaultColumnWidths;
			if (!stickyObject.orderedColumnNames) stickyObject.orderedColumnNames = defaultValue.selectedColumnNames;
			if (!stickyObject.columnWidths) stickyObject.columnWidths = defaultValue.columnWidths;
			removeOldColumns(stickyObject, defaultValue.defaultColumnNames);
			const newColumns = defaultValue.orderedColumnNames?.filter(
				(col) => !stickyObject.orderedColumnNames.includes(col)
			);
			if (newColumns?.length > 0) {
				stickyObject.orderedColumnNames = [...stickyObject.orderedColumnNames, ...newColumns];
				stickyObject.selectedColumnNames = [...(stickyObject.selectedColumnNames || []), ...newColumns];
				stickyObject.columnWidths = { ...defaultValue.columnWidths, ...stickyObject.columnWidths };
			}
		}

		return stickyObject;
	});

	const [isLoaded, setIsLoaded] = useState(false);

	const { data, isSuccess, isPending } = useQuery({
		queryKey: [`${key}`],
		queryFn: () => personSettingsService.getUserSettings(key),
		refetchOnWindowFocus: false,
	});

	useEffect(() => {
		if (isSuccess && data) {
			let settingsMap = data?.entity?.settingsMap || {};

			while (settingsMap.settingsMap && typeof settingsMap.settingsMap === 'object') {
				settingsMap = settingsMap.settingsMap;
			}

			const serverSettings = { ...data?.entity, ...settingsMap };
			delete serverSettings.settingsMap;

			if (serverSettings && Object.keys(serverSettings).length > 0) {
				let updatedSettings = { ...serverSettings };
				if (isTable) {
					updatedSettings.filters = removeInvalidFilters(updatedSettings.filters);
					updatedSettings.multiSortMeta = removeInvalidSorts(updatedSettings.multiSortMeta);
					updatedSettings.defaultColumnNames = defaultValue.defaultColumnNames;
					updatedSettings.defaultColumnWidths = defaultValue.defaultColumnWidths;
					if (!updatedSettings.orderedColumnNames)
						updatedSettings.orderedColumnNames = defaultValue.selectedColumnNames;
					if (!updatedSettings.columnWidths) updatedSettings.columnWidths = defaultValue.columnWidths;
					removeOldColumns(updatedSettings, defaultValue.defaultColumnNames);
					const newColumns = defaultValue.orderedColumnNames?.filter(
						(col) => !updatedSettings.orderedColumnNames.includes(col)
					);
					if (newColumns?.length > 0) {
						updatedSettings.orderedColumnNames = [...updatedSettings.orderedColumnNames, ...newColumns];
						updatedSettings.selectedColumnNames = [...(updatedSettings.selectedColumnNames || []), ...newColumns];
						updatedSettings.columnWidths = { ...defaultValue.columnWidths, ...updatedSettings.columnWidths };
					}
				}
				setSettings(updatedSettings);
				localStorage.setItem(key, JSON.stringify(updatedSettings));
			}
		}
		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [data, isSuccess, key, isTable]);

	// Set in an effect, as the settings are, so that both change in the same render.
	useEffect(() => {
		if (!isPending) setIsLoaded(true);
	}, [isPending]);

	const { mutate } = useMutation({
		mutationFn: (updatedSettings) => {
			setSettings(updatedSettings);
			localStorage.setItem(key, JSON.stringify(updatedSettings));
			return personSettingsService.saveUserSettings(key, updatedSettings);
		},
	});

	return { settings, isLoaded, mutate };
};
