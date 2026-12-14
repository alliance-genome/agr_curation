package org.alliancegenome.curation_api.controllers;

import static org.reflections.scanners.Scanners.TypesAnnotated;

import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.interfaces.APIVersionInterface;
import org.alliancegenome.curation_api.model.output.APIVersionInfo;
import org.alliancegenome.curation_api.services.APIVersionInfoService;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.reflections.Reflections;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class APIVersionInfoController implements APIVersionInterface {

	@Inject
	APIVersionInfoService apiVersionInfoService;

	@ConfigProperty(name = "quarkus.application.version")
	String version;

	@ConfigProperty(name = "quarkus.application.name")
	String name;

	@ConfigProperty(name = "quarkus.hibernate-search-orm.elasticsearch.hosts")
	String esHost;

	@ConfigProperty(name = "NET")
	String env;

	@ConfigProperty(name = "mati.url")
	String matiURL;

	private final TreeMap<String, String> linkMLClassVersions = new TreeMap<>();
	private final TreeMap<String, String> submittedClassVersions = new TreeMap<>();

	@PostConstruct
	void buildSchemaMaps() {
		Reflections reflections = new Reflections("org.alliancegenome.curation_api");
		Set<Class<?>> annotatedClasses = reflections.get(TypesAnnotated.with(AGRCurationSchemaVersion.class).asClass(reflections.getConfiguration().getClassLoaders()));
		for (Class<?> clazz : annotatedClasses) {
			AGRCurationSchemaVersion version = clazz.getAnnotation(AGRCurationSchemaVersion.class);
			List<String> range = apiVersionInfoService.getVersionRange(version);
			String minVersion = range.get(0);
			String maxVersion = range.get(1);
			String versionRange = minVersion.equals(maxVersion) ? minVersion : minVersion + " - " + maxVersion;
			if (apiVersionInfoService.isPartiallyImplemented(clazz, version)) {
				versionRange = versionRange + " (partial)";
			}
			linkMLClassVersions.put(clazz.getSimpleName(), versionRange);
			if (version.submitted()) {
				submittedClassVersions.put(clazz.getSimpleName(), versionRange);
			}
		}
	}

	@Override
	public APIVersionInfo get() {
		APIVersionInfo info = new APIVersionInfo();
		info.setVersion(version);
		info.setName(name);
		info.setAgrCurationSchemaVersions(new TreeMap<>(linkMLClassVersions));
		info.setSubmittedClassSchemaVersions(new TreeMap<>(submittedClassVersions));
		String[] array = esHost.split(",");
		if (array.length > 0) {
			info.setEsHost(array[0]);
		} else {
			info.setEsHost(esHost);
		}
		info.setMatiHost(matiURL);
		info.setEnv(env);
		return info;
	}
}
