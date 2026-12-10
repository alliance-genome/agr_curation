package org.alliancegenome.curation_api.model.ingest.dto.base;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * SCRUM-7071: lists the properties of a submitted ingest DTO, and of every ingest DTO nested in it,
 * that the Java DTOs had no field for (see AuditedObjectDTO.unknownProperties). Each is reported as
 * its JSON path within the record, e.g. "genomic_information_dto.biosample_agm_curie" or
 * "htp_expression_sample_location_dtos[0].anatomical_sub_structure_uberon_term_other".
 */
public final class UnknownPropertyCollector {

	private static final Map<Class<?>, List<Field>> NESTED_DTO_FIELDS = new ConcurrentHashMap<>();

	private UnknownPropertyCollector() {
	}

	public static List<String> collect(Object dto) {
		List<String> paths = new ArrayList<>();
		collect(dto, "", paths);
		return paths;
	}

	private static void collect(Object value, String path, List<String> paths) {
		if (value instanceof AuditedObjectDTO dto) {
			if (dto.getUnknownProperties() != null) {
				for (String name : dto.getUnknownProperties().keySet()) {
					paths.add(path.isEmpty() ? name : path + "." + name);
				}
			}
			for (Field field : nestedDtoFields(dto.getClass())) {
				Object fieldValue;
				try {
					fieldValue = field.get(dto);
				} catch (IllegalAccessException e) {
					throw new IllegalStateException(e);
				}
				String name = jsonName(field);
				collect(fieldValue, path.isEmpty() ? name : path + "." + name, paths);
			}
		} else if (value instanceof Collection<?> collection) {
			int i = 0;
			for (Object element : collection) {
				collect(element, path + "[" + i++ + "]", paths);
			}
		}
	}

	// Only fields that can hold a DTO are walked: a DTO type, or any collection (element type is
	// checked at runtime). Plain values (strings, numbers, lists of strings) are skipped cheaply.
	private static List<Field> nestedDtoFields(Class<?> dtoClass) {
		return NESTED_DTO_FIELDS.computeIfAbsent(dtoClass, c -> {
			List<Field> fields = new ArrayList<>();
			for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
				for (Field field : k.getDeclaredFields()) {
					if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())) {
						continue;
					}
					if (AuditedObjectDTO.class.isAssignableFrom(field.getType()) || Collection.class.isAssignableFrom(field.getType())) {
						field.setAccessible(true);
						fields.add(field);
					}
				}
			}
			return fields;
		});
	}

	private static String jsonName(Field field) {
		JsonProperty jsonProperty = field.getAnnotation(JsonProperty.class);
		return jsonProperty != null && !jsonProperty.value().isEmpty() ? jsonProperty.value() : field.getName();
	}
}
