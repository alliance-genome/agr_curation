import { canRerunFile, loadTypeClasses } from '../loadFileRerun';

// The API's schema version range for each DTO class, as /api/version returns agrCurationSchemaVersions
const classVersions = {
	GeneDTO: '2.0.0 - 2.21.0',
	GeneDiseaseAnnotationDTO: '2.0.0 - 2.21.0',
	AlleleDiseaseAnnotationDTO: '2.0.0 - 2.21.0',
	CassetteDTO: '2.12.0 - 2.21.0',
	NucleicAcidLibraryDTO: '2.21.0 - 2.22.0',
};

describe('canRerunFile', () => {
	it.each(['VARIATION', 'VEPTRANSCRIPT', 'VEPGENE', 'GEOXREF', 'ONTOLOGY', 'GAF', 'EXPRESSION_ATLAS', 'GFF_GENE'])(
		'allows a %s file without a schema version',
		(loadType) => {
			expect(canRerunFile(undefined, loadType, classVersions).status).toBe(true);
			expect(canRerunFile(null, loadType, classVersions).status).toBe(true);
		}
	);

	it('allows a non-LinkML file with a schema version', () => {
		expect(canRerunFile('2.21.0', 'VARIATION', classVersions).status).toBe(true);
	});

	it('allows a non-LinkML file before the API version is known', () => {
		expect(canRerunFile(undefined, 'VARIATION', undefined).status).toBe(true);
	});

	it('allows a LinkML file whose version is within the range', () => {
		expect(canRerunFile('2.14.0', 'GENE', classVersions)).toEqual({ status: true, reason: 'Success' });
	});

	it('refuses a LinkML file without a schema version', () => {
		expect(canRerunFile(undefined, 'GENE', classVersions)).toEqual({
			status: false,
			reason: 'No File Version sent to method: fileWithinSchemaRange',
		});
	});

	it.each(['1.9.0', '2.22.0', '3.0.0'])('refuses a LinkML file with version %s, outside the range', (version) => {
		const result = canRerunFile(version, 'GENE', classVersions);
		expect(result.status).toBe(false);
		expect(result.reason).toContain('Version miss match: ' + version);
	});

	it('refuses a LinkML file whose version is not a version number', () => {
		expect(canRerunFile('main', 'GENE', classVersions)).toEqual({
			status: false,
			reason: 'File Version is not a version number: main',
		});
	});

	it('refuses a LinkML file when one of its classes has no version range', () => {
		const result = canRerunFile('2.14.0', 'DISEASE_ANNOTATION', classVersions);
		expect(result.status).toBe(false);
		expect(result.reason).toBe('No Java Class Version found for: AGMDiseaseAnnotationDTO');
	});

	it('refuses a LinkML file before the API version is known', () => {
		expect(canRerunFile('2.14.0', 'GENE', undefined).status).toBe(false);
	});

	it('checks the direct LinkML loads added to the list', () => {
		expect(canRerunFile(undefined, 'CASSETTE', classVersions).status).toBe(false);
		expect(canRerunFile('2.11.0', 'CASSETTE', classVersions).status).toBe(false);
		expect(canRerunFile('2.12.0', 'CASSETTE', classVersions).status).toBe(true);
		[
			'TRANSGENIC_TOOL',
			'CONSTRUCT_CASSETTE_ASSOCIATION',
			'CASSETTE_GENOMIC_ENTITY_ASSOCIATION',
			'CASSETTE_TRANSGENIC_TOOL_ASSOCIATION',
			'CASSETTE_STR_ASSOCIATION',
			'AGM_AGM_ASSOCIATION',
		].forEach((loadType) => expect(loadTypeClasses.has(loadType)).toBe(true));
	});

	it('checks the nucleic acid library load against NucleicAcidLibraryDTO', () => {
		expect(loadTypeClasses.get('NUCLEIC_ACID_LIBRARY')).toEqual(['NucleicAcidLibraryDTO']);
		expect(canRerunFile('2.22.0', 'NUCLEIC_ACID_LIBRARY', classVersions).status).toBe(true);
		expect(canRerunFile('2.20.0', 'NUCLEIC_ACID_LIBRARY', classVersions).status).toBe(false);
		expect(canRerunFile(undefined, 'NUCLEIC_ACID_LIBRARY', classVersions).status).toBe(false);
	});
});
