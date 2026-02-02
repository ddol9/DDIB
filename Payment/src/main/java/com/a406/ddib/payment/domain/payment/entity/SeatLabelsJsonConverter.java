package com.a406.ddib.payment.domain.payment.entity;

import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.global.exception.CommonErrorCode;
import com.a406.ddib.payment.global.exception.CustomException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.ArrayList;
import java.util.List;

@Converter
public class SeatLabelsJsonConverter implements AttributeConverter<List<String>, String> {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
	private static final TypeReference<List<String>> LIST_TYPE = new TypeReference<>() {
	};
	private static final String EMPTY_JSON_ARRAY = "[]";

	@Override
	public String convertToDatabaseColumn(List<String> attribute) {
		if (attribute == null || attribute.isEmpty()) {
			return EMPTY_JSON_ARRAY;
		}
		try {
			return OBJECT_MAPPER.writeValueAsString(attribute);
		} catch (JsonProcessingException e) {
			throw new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	public List<String> convertToEntityAttribute(String dbData) {
		if (dbData == null || dbData.isBlank()) {
			return new ArrayList<>();
		}
		try {
			return OBJECT_MAPPER.readValue(dbData, LIST_TYPE);
		} catch (JsonProcessingException e) {
			try {
				String unquoted = OBJECT_MAPPER.readValue(dbData, String.class);
				return OBJECT_MAPPER.readValue(unquoted, LIST_TYPE);
			} catch (JsonProcessingException nested) {
				throw new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR);
			}
		}
	}
}
