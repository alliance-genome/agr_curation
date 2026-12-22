/**
 * Whether a load file can be rerun from the Data Loads page (SCRUM-7105).
 *
 * A LinkML submission file carries the schema version it was written for, and it can only be rerun if
 * that version is within the API's range for every DTO class of its load type. Other files (FMS,
 * ontology, GAF, GFF, Expression Atlas, ...) have no schema version and can always be rerun.
 */

// The LinkML load types and the DTO classes each one loads, whose schema version ranges a file must
// fall within. A load type not listed here is not checked.
export const loadTypeClasses = new Map([
	// All these DTO class names need to match the class name in java
	[
		'FULL_INGEST',
		[
			'GeneDiseaseAnnotationDTO',
			'AlleleDiseaseAnnotationDTO',
			'AGMDiseaseAnnotationDTO',
			'GeneDTO',
			'AlleleDTO',
			'AffectedGenomicModelDTO',
			// 'VariantDTO',
			'ConstructDTO',
			'AlleleGeneAssociationDTO',
			'ConstructGenomicEntityAssociationDTO',
		],
	],
	['DISEASE_ANNOTATION', ['GeneDiseaseAnnotationDTO', 'AlleleDiseaseAnnotationDTO', 'AGMDiseaseAnnotationDTO']],
	['GENE_DISEASE_ANNOTATION', ['GeneDiseaseAnnotationDTO']],
	['ALLELE_DISEASE_ANNOTATION', ['AlleleDiseaseAnnotationDTO']],
	['AGM_DISEASE_ANNOTATION', ['AGMDiseaseAnnotationDTO']],
	['GENE', ['GeneDTO']],
	['ALLELE', ['AlleleDTO']],
	['AGM', ['AffectedGenomicModelDTO']],
	// ['VARIANT', ['VariantDTO']],
	['CONSTRUCT', ['ConstructDTO']],
	['CASSETTE', ['CassetteDTO']],
	['TRANSGENIC_TOOL', ['TransgenicToolDTO']],
	['ANTIBODY', ['AntibodyDTO']],
	['STR', ['SequenceTargetingReagentDTO']],
	['STR_GENE_ASSOCIATION', ['StrGeneAssociationDTO']],
	['NUCLEIC_ACID_LIBRARY', ['NucleicAcidLibraryDTO']],
	['AGM_AGM_ASSOCIATION', ['AgmAgmAssociationDTO']],
	['AGM_ASSOCIATION', ['AgmAgmAssociationDTO', 'AgmAlleleAssociationDTO', 'AgmSequenceTargetingReagentAssociationDTO']],
	['ALLELE_ASSOCIATION', ['AlleleGeneAssociationDTO']],
	['CONSTRUCT_ASSOCIATION', ['ConstructGenomicEntityAssociationDTO']],
	['CONSTRUCT_CASSETTE_ASSOCIATION', ['ConstructCassetteAssociationDTO']],
	['CASSETTE_GENOMIC_ENTITY_ASSOCIATION', ['CassetteGenomicEntityAssociationDTO']],
	['CASSETTE_TRANSGENIC_TOOL_ASSOCIATION', ['CassetteTransgenicToolAssociationDTO']],
	['CASSETTE_STR_ASSOCIATION', ['CassetteStrAssociationDTO']],
	['HTP_EXPRESSION_DATASET_ANNOTATION', ['HTPExpressionDatasetAnnotationDTO']],
	['HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION', ['HTPExpressionDatasetSampleAnnotationDTO']],
]);

/**
 * Whether a load file can be rerun.
 *
 * @param fileVersion the file's LinkML schema version, if any
 * @param loadType the load's backend bulk load type
 * @param classVersions the API's schema version range for each DTO class (agrCurationSchemaVersions)
 * @returns {{status: boolean, reason: string}} the reason says why a file can't be rerun
 */
export const canRerunFile = (fileVersion, loadType, classVersions) => {
	if (!loadTypeClasses.has(loadType)) {
		return { status: true, reason: 'Not a LinkML load type' };
	}
	return fileWithinSchemaRange(fileVersion, loadType, classVersions);
};

export const fileWithinSchemaRange = (fileVersion, loadType, classVersions) => {
	if (!fileVersion) {
		return { status: false, reason: 'No File Version sent to method: fileWithinSchemaRange' };
	}
	if (!classVersions) {
		return { status: false, reason: 'No Class Version sent to method: fileWithinSchemaRange' };
	}

	const fileVersionParts = parseVersionString(fileVersion);
	if (!fileVersionParts) {
		return { status: false, reason: 'File Version is not a version number: ' + fileVersion };
	}

	let loadedClasses = [];
	if (loadTypeClasses.has(loadType)) {
		loadedClasses = loadTypeClasses.get(loadType);
	} else {
		console.error('Unrecognized load type ' + loadType);
	}

	for (const loadedClass of loadedClasses) {
		const classVersionRange = classVersions[loadedClass];
		if (!classVersionRange) {
			return { status: false, reason: 'No Java Class Version found for: ' + loadedClass };
		}

		let minMaxVersions = classVersionRange.includes('-')
			? classVersionRange.split(' - ')
			: [classVersionRange, classVersionRange];
		if (minMaxVersions.length === 0 || minMaxVersions.length > 2) {
			return { status: false, reason: 'No Java Class Version Range for: ' + loadedClass };
		}
		let minMaxVersionParts = [];
		minMaxVersions.forEach((version, ix) => {
			minMaxVersionParts[ix] = parseVersionString(version);
		});

		const minVersionParts = minMaxVersionParts[0];
		if (minMaxVersions.length === 1) {
			if (
				minVersionParts[0] !== fileVersionParts[0] ||
				minVersionParts[1] !== fileVersionParts[1] ||
				minVersionParts[2] !== fileVersionParts[2]
			) {
				return { status: false, reason: 'Version miss match: ' + fileVersion + ' != ' + classVersionRange };
			}
		}
		const maxVersionParts = minMaxVersionParts[1];
		// check not lower than min version
		if (fileVersionParts[0] < minVersionParts[0]) {
			return {
				status: false,
				reason: 'Version miss match: ' + fileVersion + ' not in range (' + classVersionRange + ') ',
			};
		}
		if (fileVersionParts[0] === minVersionParts[0]) {
			if (fileVersionParts[1] < minVersionParts[1]) {
				return {
					status: false,
					reason: 'Version miss match: ' + fileVersion + ' not in range (' + classVersionRange + ') ',
				};
			}
			if (fileVersionParts[1] === minVersionParts[1]) {
				if (fileVersionParts[2] < minVersionParts[2]) {
					return {
						status: false,
						reason: 'Version miss match: ' + fileVersion + ' not in range (' + classVersionRange + ') ',
					};
				}
			}
		}
		// check not higher than max version
		if (fileVersionParts[0] > maxVersionParts[0]) {
			return {
				status: false,
				reason: 'Version miss match: ' + fileVersion + ' not in range (' + classVersionRange + ') ',
			};
		}
		if (fileVersionParts[0] === maxVersionParts[0]) {
			if (fileVersionParts[1] > maxVersionParts[1]) {
				return {
					status: false,
					reason: 'Version miss match: ' + fileVersion + ' not in range (' + classVersionRange + ') ',
				};
			}
			if (fileVersionParts[1] === maxVersionParts[1]) {
				if (fileVersionParts[2] > maxVersionParts[2]) {
					return {
						status: false,
						reason: 'Version miss match: ' + fileVersion + ' not in range (' + classVersionRange + ') ',
					};
				}
			}
		}
	}
	return { status: true, reason: 'Success' };
};

// The [major, minor, patch] numbers of a version such as v2.14.0, or null if it has none (e.g. "main")
export const parseVersionString = (version) => {
	const regexp = /(?<major>\d+)\.(?<minor>\d+)\.?(?<patch>\d*)/;
	const match = version.match(regexp);
	if (!match) {
		return null;
	}
	const versionParts = match.groups;
	const majorVersion = versionParts.major ? parseInt(versionParts.major) : 0;
	const minorVersion = versionParts.minor ? parseInt(versionParts.minor) : 0;
	const patchVersion = versionParts.patch ? parseInt(versionParts.patch) : 0;

	return [majorVersion, minorVersion, patchVersion];
};
