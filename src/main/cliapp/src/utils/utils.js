import { confirmDialog } from 'primereact/confirmdialog';
import { SORT_FIELDS } from '../constants/SortFields';

import { FIELD_SETS } from '../constants/FilterFields';
import { Endpoints } from '../constants/Endpoints';
import { getModTaxa, getCanonicalTaxa } from '../constants/speciesTaxa';
import { getEffectiveStaffGroups } from './affiliation';
import { ValidationService } from '../service/ValidationService';

export function returnSorted(event, originalSort) {
	let found = false;
	let replace = false;
	let newSort = [...originalSort];

	if (event.multiSortMeta.length > 0) {
		newSort.forEach((o) => {
			if (o.field === event.multiSortMeta[0].field) {
				if (o.order === event.multiSortMeta[0].order) {
					replace = true;
					found = true;
				} else {
					o.order = event.multiSortMeta[0].order;
					found = true;
				}
			}
		});
	} else {
		newSort = [];
	}

	if (!found) {
		return newSort.concat(event.multiSortMeta);
	} else {
		if (replace) {
			return event.multiSortMeta;
		} else {
			return newSort;
		}
	}
}

export function trimWhitespace(value) {
	return value?.replace(/\s{2,}/g, ' ').trim();
}

export function filterColumns(columns, selectedColumnNames) {
	const filteredColumns = columns.filter((col) => {
		return selectedColumnNames?.includes(col.header);
	});
	return filteredColumns;
}

export function orderColumns(columns, orderedColumnNames) {
	if (!orderedColumnNames) return columns;
	let orderedColumns = [];
	orderedColumnNames.forEach((columnName) => {
		var column = columns.find((col) => col.header === columnName); // Once column names change it can't be assumed that everyones settings are changed.
		if (column) {
			orderedColumns.push(column);
		}
	});
	return orderedColumns;
}
export function orderColumnFields(
	columns,
	orderedColumnNames,
	isEditable,
	deletionEnabled,
	duplicationEnabled,
	hasDetails
) {
	if (!orderedColumnNames) return columns;
	let orderedColumnFields = [];
	orderedColumnNames.forEach((columnName) => {
		let column = columns.find((col) => col.header === columnName);
		if (column) {
			orderedColumnFields.push(column.columnKey || column.field);
		}
	});

	if (hasDetails) orderedColumnFields.unshift('details');
	if (duplicationEnabled) orderedColumnFields.unshift('duplicate');
	if (deletionEnabled) orderedColumnFields.unshift('delete');
	if (isEditable) orderedColumnFields.unshift('rowEditor');

	return orderedColumnFields;
}

export function reorderArray(array, from, to) {
	const item = array.splice(from, 1);
	array.splice(to, 0, item[0]);
	return array;
}

export function restoreTableState(
	columns,
	dataTable,
	orderedColumnNames,
	isEditable,
	deletionEnabled,
	duplicationEnabled,
	hasDetails,
	tableState
) {
	let initalColumnOrderFields = orderColumnFields(
		columns,
		orderedColumnNames,
		isEditable,
		deletionEnabled,
		duplicationEnabled,
		hasDetails
	);

	const newState = {
		first: tableState.first,
		rows: tableState.rows,
		multisortmeta: tableState.multisortmeta,
		filters: tableState.filters,
		columnWidths: '',
		tableWidth: '',
		columnOrder: initalColumnOrderFields,
	};

	dataTable.current.restoreTableState(newState);
}

// ToDo: Create enumeration
export function getEntityType(entity) {
	if (entity.curie && entity.curie.startsWith('AGR:AGR-Reference-')) {
		return 'Literature';
	}
	if (entity.conditionSummary) {
		return 'Experiment Condition';
	}
	return 'Unknown Entity';
}

/**
 * What a failed request says went wrong: the API's error message, or failing that the response's status, or
 * failing that the error's own message, for a request that got no response.
 *
 * @param {Object} error the rejected request's error
 * @returns {string}
 */
export const errorMessageOf = (error) =>
	error?.response?.data?.errorMessage ||
	(error?.response ? `${error.response.status} ${error.response.statusText}`.trim() : error?.message);

/**
 * @param {string} text such as a sub-resource's label
 * @returns {string} the text with its first letter in upper case, for the start of a message
 */
export const capitalize = (text) => `${text.charAt(0).toUpperCase()}${text.slice(1)}`;

/**
 * Percent-encodes an identifier for use as one URL path segment. Characters such as #, ? and /
 * that would otherwise end or split the segment are encoded, as is every other reserved
 * character; colons are left as-is, since they are legal in a path segment and appear in every
 * curie.
 *
 * @param {string} identifier a curie, primary external id or MOD internal id
 * @returns {string} the identifier, safe to place between two slashes of a path
 */
export const encodeIdentifier = (identifier) => encodeURIComponent(identifier).replace(/%3A/g, ':');

/**
 * The identifier a detail-page link or request uses for an entity: its AGRKB curie, which names
 * exactly one entity, or getIdentifier's choice when it has none.
 *
 * @param {Object} entity
 * @returns {string|null}
 */
export const getDetailIdentifier = (entity) => entity?.curie || getIdentifier(entity);

export function getIdentifier(data) {
	if (!data) {
		return null;
	}
	if (data.primaryExternalId) {
		return data.primaryExternalId;
	}
	if (data.modInternalId) {
		return data.modInternalId;
	}
	if (data.curie) {
		return data.curie;
	}
	return '';
}

export const getGenomicEntityText = (genomicEntity) => {
	if (genomicEntity.geneSymbol) return genomicEntity.geneSymbol.displayText;
	if (genomicEntity.alleleSymbol) return genomicEntity.alleleSymbol.displayText;
	if (genomicEntity.geneFullName) return genomicEntity.geneFullName.displayText;
	if (genomicEntity.alleleFullName) return genomicEntity.alleleFullName.displayText;
	if (genomicEntity.agmFullName) return genomicEntity.agmFullName.displayText;
	if (genomicEntity.name) return genomicEntity.name;
	return null;
};

export const getGenomicEntityName = (genomicEntity) => {
	if (genomicEntity.geneFullName) return genomicEntity.geneFullName.displayText;
	if (genomicEntity.alleleFullName) return genomicEntity.alleleFullName.displayText;
	if (genomicEntity.agmFullName) return genomicEntity.agmFullName.displayText;
	if (genomicEntity.name) return genomicEntity.name;
	return null;
};

// A formatting tag (no attributes), a link opening tag with an http(s) href (optionally followed by the target and
// rel attributes a sanitized link carries), a link closing tag, or a lone angle bracket.
const FORMATTING_TAG_LINK_OR_ANGLE_BRACKET =
	/<(\/?)(sup|sub|i|b|em|small)>|<a\s+href=(["'])(https?:\/\/[^"'<>\s]+)\3(?:\s+target=(["'])_blank\5)?(?:\s+rel=(["'])noopener noreferrer\6)?\s*>|<\/a>|[<>]/gi;

/**
 * Makes text safe to render as HTML while keeping its formatting tags (`sup`, `sub`, `i`, `b`, `em`, `small`,
 * without attributes) and its http(s) links. A link keeps only its href and opens in a new tab. Any other `<` or
 * `>` is escaped so it shows as text, closing tags with no matching opening tag are dropped, and tags left open
 * are closed at the end. Entities such as `&Delta;` are kept.
 *
 * @param {string} [html] - the text, possibly containing formatting tags and links
 * @returns {string} the sanitized HTML, or an empty string when there is no text
 */
export const sanitizeFormattingHtml = (html) => {
	if (html === null || html === undefined) return '';

	const openTags = [];
	const closeTags = (tags) =>
		tags
			.reverse()
			.map((tag) => `</${tag}>`)
			.join('');
	const closeTag = (tag) => {
		const openIndex = openTags.lastIndexOf(tag);
		if (openIndex === -1) return '';
		return closeTags(openTags.splice(openIndex));
	};

	const sanitized = String(html).replace(
		FORMATTING_TAG_LINK_OR_ANGLE_BRACKET,
		(match, closingSlash, tagName, hrefQuote, href) => {
			if (tagName) {
				const tag = tagName.toLowerCase();
				if (closingSlash) return closeTag(tag);
				openTags.push(tag);
				return `<${tag}>`;
			}
			if (href) {
				openTags.push('a');
				return `<a href="${href}" target="_blank" rel="noopener noreferrer">`;
			}
			if (match.toLowerCase() === '</a>') return closeTag('a');
			return match === '<' ? '&lt;' : '&gt;';
		}
	);

	return sanitized + closeTags(openTags);
};

/**
 * An entity's label followed by its identifier in parentheses, as sanitized HTML. The label is sanitized on
 * its own, so a formatting tag it leaves open is closed before the identifier.
 *
 * @param {string} [label] - the entity's symbol or name, possibly containing formatting tags
 * @param {string} [identifier] - the entity's identifier
 * @returns {string} "label (identifier)", or whichever of the two exists, or an empty string
 */
export const labelWithIdentifier = (label, identifier) => {
	const sanitizedLabel = sanitizeFormattingHtml(label);
	const sanitizedIdentifier = sanitizeFormattingHtml(identifier);
	if (sanitizedLabel && sanitizedIdentifier) return `${sanitizedLabel} (${sanitizedIdentifier})`;
	return sanitizedLabel || sanitizedIdentifier;
};

export function getRefStrings(referenceItems) {
	if (!referenceItems) return;

	let refStrings = [];
	referenceItems.forEach((referenceItem) => {
		refStrings.push(getRefString(referenceItem));
	});

	return refStrings.sort();
}

export function getRefString(referenceItem) {
	if (!referenceItem) return;

	if (!referenceItem.cross_references && !referenceItem.crossReferences) return referenceItem.curie;

	let xrefCuries = [];
	if (referenceItem.cross_references) {
		referenceItem.cross_references.forEach((x, i) => xrefCuries.push(x.curie));
	} else {
		referenceItem.crossReferences.forEach((x, i) => xrefCuries.push(x.referencedCurie));
	}

	if (xrefCuries.length === 0) return referenceItem.curie;

	if (xrefCuries.length === 1) return xrefCuries[0] + ' (' + referenceItem.curie + ')';

	let sortedCuries = [];
	if (indexWithPrefix(xrefCuries, 'PMID:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'PMID:'), 1));
	}
	if (indexWithPrefix(xrefCuries, 'FB:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'FB:'), 1));
	}
	if (indexWithPrefix(xrefCuries, 'MGI:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'MGI:'), 1));
	}
	if (indexWithPrefix(xrefCuries, 'RGD:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'RGD:'), 1));
	}
	if (indexWithPrefix(xrefCuries, 'SGD:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'SGD:'), 1));
	}
	if (indexWithPrefix(xrefCuries, 'WB:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'WB:'), 1));
	}
	if (indexWithPrefix(xrefCuries, 'ZFIN:') > -1) {
		sortedCuries.push(xrefCuries.splice(indexWithPrefix(xrefCuries, 'ZFIN:'), 1));
	}
	if (xrefCuries.length > 0) {
		sortedCuries = sortedCuries.concat(xrefCuries.sort());
	}
	sortedCuries.push(referenceItem.curie);

	let primaryXrefCurie = sortedCuries.splice(0, 1);

	return primaryXrefCurie + ' (' + sortedCuries.join('|') + ')';
}

function indexWithPrefix(array, prefix) {
	for (var i = 0; i < array.length; i++) {
		if (array[i].startsWith(prefix)) {
			return i;
		}
	}
	return -1;
}

export function genericConfirmDialog({ header, message, accept, reject }) {
	confirmDialog({
		message,
		header,
		acceptClassName: 'p-button-danger',
		icon: 'pi pi-info-circle',
		accept,
		reject,
	});
}

function containsMatch(inputValue, selectedItem) {
	for (const part of inputValue.split(/[^a-z0-9]/i)) {
		if (part.length > 0 && selectedItem.indexOf(part) !== -1) return 1;
	}
	return 0;
}

export function filterDropDownObject(inputValue, object) {
	const trimmedValue = trimWhitespace(inputValue.toLowerCase());
	let _object = structuredClone(object);

	if (_object.geneSystematicName) {
		if (containsMatch(trimmedValue, _object.geneSystematicName.displayText.toString().toLowerCase()) === 0)
			_object = { ..._object, geneSystematicName: {} };
	}

	const listFields = new Map([
		['synonyms', 'name'],
		['crossReferences', 'displayName'],
		['cross_references', 'curie'],
		['secondaryIdentifiers', ''],
		['geneSynonyms', 'displayText'],
		['geneSecondaryIds', 'secondaryId'],
		['alleleSynonyms', 'displayText'],
		['alleleSecondaryIds', 'secondaryId'],
	]);

	listFields.forEach(function (subField, field) {
		if (_object[field] && _object[field]?.length > 0) {
			const filteredItems = [];
			_object[field].forEach((item) => {
				let selectedItemValue = '';
				if ((field === 'synonyms' && !item.name) || subField === '') {
					selectedItemValue = item;
				} else {
					selectedItemValue = item[subField];
				}

				if (containsMatch(trimmedValue, selectedItemValue.toString().toLowerCase())) filteredItems.push(item);
			});
			_object[field] = filteredItems;
		}
	});

	return _object;
}

export function onSelectionOver(event, item, query, op, setAutocompleteHoverItem) {
	const _item = filterDropDownObject(query, item);
	setAutocompleteHoverItem(_item);
	op.current.show(event);
}

export function autocompleteSearch(
	searchService,
	endpoint,
	filterName,
	filter,
	setSuggestions,
	otherFilters = {},
	applyObsoleteFilter = true
) {
	const obsoleteFilter =
		applyObsoleteFilter && endpoint !== Endpoints.Document.LITERATURE_REFERENCE
			? {
					obsoleteFilter: {
						obsolete: {
							queryString: false,
						},
					},
				}
			: {};
	searchService
		.search(endpoint, 15, 0, [], { [filterName]: filter, ...otherFilters, ...obsoleteFilter })
		.then((data) => {
			if (data.results?.length > 0) {
				setSuggestions(data.results);
			} else {
				setSuggestions([]);
			}
		});
}

export function buildAutocompleteFilter(event, autocompleteFields) {
	let filter = {};
	autocompleteFields.forEach((field) => {
		filter[field] = {
			queryString: event.query,
			tokenOperator: 'AND',
			useKeywordFields: true,
		};
	});

	return filter;
}

// Resolve the taxon curies the current curator's autocompletes should be limited
// to: the union of their MOD species (from the cognito `*Staff` groups)
// The MOD->taxa mapping comes from the Species table via the
// speciesTaxa cache (loaded by useSpeciesTaxa); returns [] until it has loaded.
// See constants/speciesTaxa.js (SCRUM-6220).
export function getCuratorTaxonCuries() {
	// Effective groups honor a tester's client-side affiliation override (SCRUM-2831),
	// so subject / bio-entity autocompletes narrow to the overridden MOD's species.
	const groups = getEffectiveStaffGroups();
	const taxa = groups
		.filter((group) => group.includes('Staff'))
		.map((group) => group.replace('Staff', ''))
		.flatMap((mod) => getModTaxa(mod) || []);
	const unique = [...new Set(taxa)];
	return unique.length > 0 ? unique : [...getCanonicalTaxa()];
}

// Build an `otherFilters` fragment that constrains an entity autocomplete to the
// curator's species (a hard constraint). The taxon curies are OR'd within one
// filter group, which `BaseSQLDAO.searchByParams` AND's against the typed-query
// filter. Use for the Gene/Allele/AGM subject / genetic-modifier / asserted fields.
// Returns an empty object (no species narrowing) when the species cache has not
// loaded yet, so an early search degrades to unfiltered rather than an empty query.
export function buildCuratorSpeciesFilter() {
	const taxa = getCuratorTaxonCuries();
	if (taxa.length === 0) return {};
	return {
		speciesFilter: {
			'taxon.curie': {
				queryString: taxa.join(' '),
				tokenOperator: 'OR',
				useKeywordFields: true,
			},
		},
	};
}

const isPropValuesEqual = (subject, target, propName) => {
	return subject[propName] === target[propName];
};

export function getUniqueItemsByProperty(items, propName) {
	return items.filter(
		(item, index, array) =>
			item[propName] == null || index === array.findIndex((foundItem) => isPropValuesEqual(foundItem, item, propName))
	);
}

/**
 * Checks that a disease annotation's subject and SGD strain background were picked from the suggestions. Typed text
 * leaves an object with a single property. Sets an error on each field that fails, and clears it on each that passes.
 *
 * @param {Object} updatedRow - the edited annotation
 * @param {(update: (uiErrorMessages: Object) => Object) => void} setUiErrorMessages - updates the errors, keyed by row
 *   index and then field
 * @param {{index: number}} event - the row save event, with the row's index
 * @param {{current: boolean}} areUiErrors - a ref, set to true when a field fails
 */
export function validateBioEntityFields(updatedRow, setUiErrorMessages, event, areUiErrors) {
	const bioEntityFieldNames = ['diseaseAnnotationSubject', 'sgdStrainBackground'];

	bioEntityFieldNames.forEach((field) => {
		if (updatedRow[field] && Object.keys(updatedRow[field]).length === 1) {
			const errorObject = {
				severity: 'error',
				message: 'Must select from autosuggest',
			};
			setUiErrorMessages((uiErrorMessages) => {
				const _uiErrorMessages = structuredClone(uiErrorMessages);
				if (!_uiErrorMessages[event.index]) _uiErrorMessages[event.index] = {};
				_uiErrorMessages[event.index][field] = errorObject;
				return _uiErrorMessages;
			});

			areUiErrors.current = true;
		} else {
			setUiErrorMessages((uiErrorMessages) => {
				const _uiErrorMessages = structuredClone(uiErrorMessages);
				if (_uiErrorMessages[event.index]) _uiErrorMessages[event.index][field] = null;
				return _uiErrorMessages;
			});
		}
	});
}

export const removeInvalidFilters = (currentFilters) => {
	const currentFiltersCopy = structuredClone(currentFilters);

	if (currentFiltersCopy && Object.keys(currentFiltersCopy).length > 0) {
		const invalidFilters = [];

		let validFilters = {};
		Object.entries(FIELD_SETS).forEach(([key, value]) => {
			validFilters[[FIELD_SETS[key].filterName]] = value;
		});

		for (let filterName in currentFiltersCopy) {
			if (validFilters[filterName]) {
				let validFields = validFilters[filterName].fields;
				const invalidFields = [];
				for (let fieldName in currentFiltersCopy[filterName]) {
					if (!validFields.includes(fieldName)) {
						invalidFields.push(fieldName);
					}
				}
				invalidFields.forEach((fieldName) => {
					delete currentFiltersCopy[filterName][fieldName];
				});
				if (Object.keys(currentFiltersCopy[filterName]).length === 0) {
					delete currentFiltersCopy[filterName];
				}
			} else {
				invalidFilters.push(filterName);
			}
		}
		invalidFilters.forEach((filterName) => {
			delete currentFiltersCopy[filterName];
		});
	}

	return currentFiltersCopy;
};

export const removeInvalidSorts = (currentSorts) => {
	const currentSortsCopy = structuredClone(currentSorts);

	let invalidSorts = [];
	if (!currentSortsCopy || currentSortsCopy.length === 0) {
		return currentSortsCopy;
	} else {
		currentSortsCopy.forEach((sort) => {
			if (!SORT_FIELDS.includes(sort.field)) invalidSorts.push(sort.field);
		});
		invalidSorts.forEach((field) => {
			currentSortsCopy.splice(
				currentSortsCopy.findIndex((sort) => sort.field === field),
				1
			);
		});
	}

	return currentSortsCopy;
};

export const validate = async (entities, endpoint, validationService) => {
	const validationResultsArray = [];
	for (const entity of entities) {
		const result = await validationService.validate(endpoint, entity);
		validationResultsArray.push(result);
	}
	return validationResultsArray;
};

export const validateTable = async (endpoint, errorType, table, dispatch) => {
	if (!table) return false;
	const validationService = new ValidationService();
	const results = await validate(table, endpoint, validationService);
	const errors = {};
	let anyErrors = false;
	results.forEach((result, index) => {
		const { isError, data } = result;
		if (isError) {
			const { dataKey } = table[index];
			errors[dataKey] = {};
			if (!data) return;
			Object.keys(data).forEach((field) => {
				errors[dataKey][field] = {
					severity: 'error',
					message: data[field],
				};
			});
			anyErrors = true;
		}
	});
	dispatch({ type: 'UPDATE_ERROR_MESSAGES', errorType: errorType, errorMessages: errors });
	return anyErrors;
};

//handles optional autocomplete fields so that a string isn't sent to the backend
//when a value is removed or not selected from the dropdown
export const processOptionalField = (eventValue) => {
	if (!eventValue || eventValue === '') return null;
	if (!eventValue.curie) return { curie: eventValue };
	return eventValue;
};

/**
 * The value a detail page form holds for an ontology term picked in an autosuggest. The autosuggest hands back the
 * picked term, `{curie}` holding typed text so the field shows it and the API can reject it, or null once emptied,
 * which is held as a term with a blank curie.
 *
 * @param {Object|null} value the autosuggest's value
 * @returns {Object} the term to hold
 */
export const termFrom = (value) => value ?? { curie: '' };

export const setNewEntity = (tableState, setEntities, newEntity, queryClient) => {
	if (!tableState || !setEntities || !newEntity) return;

	if (
		(tableState.filters && Object.keys(tableState.filters).length > 0) ||
		(tableState.multiSortMeta && tableState.multiSortMeta.length > 0) ||
		tableState.page > 0
	) {
		//Invalidating the query immediately after success leads to api results that don't always include the new entity
		setTimeout(() => {
			queryClient.invalidateQueries([tableState.tableKeyName]);
		}, 1000);
		return;
	}

	// Adds new entity to the top of the entities array when there are no filters, sorting, or pagination applied.
	setEntities((previousEntities) => {
		return [newEntity, ...previousEntities];
	});
};
