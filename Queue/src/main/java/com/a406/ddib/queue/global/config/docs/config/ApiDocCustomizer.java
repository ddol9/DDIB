package com.a406.ddib.queue.global.config.docs.config;

import com.a406.ddib.queue.global.config.docs.annotation.ApiDoc;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springdoc.core.customizers.OperationCustomizer;

@Component
public class ApiDocCustomizer implements OperationCustomizer {

    private static final String MEDIA_TYPE_JSON = "application/json";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        // findMergedAnnotation will resolve meta-annotations such as @AdminAuthApiDocs.Login
        ApiDoc apiDoc = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(), ApiDoc.class);
        if (apiDoc == null) {
            return operation;
        }

        operation.setSummary(apiDoc.summary());
        operation.setDescription(apiDoc.description());

        ApiResponses responses = operation.getResponses();
        if (responses == null) {
            responses = new ApiResponses();
        }

        ApiResponse response = new ApiResponse().description(apiDoc.summary());
        Content content = buildContent(apiDoc);
        if (content != null) {
            response.content(content);
        }
        responses.addApiResponse(apiDoc.successStatus(), response);

        operation.setResponses(responses);
        return operation;
    }

    private Content buildContent(ApiDoc apiDoc) {
        boolean hasContent = false;
        MediaType mediaType = new MediaType();

        if (!apiDoc.responseExample().isEmpty()) {
            mediaType.addExamples("example", new Example().value(parseExample(apiDoc.responseExample())));
            hasContent = true;
        }

        Schema<?> schema = buildSchema(apiDoc.responseSchema());
        if (schema != null) {
            mediaType.schema(schema);
            hasContent = true;
        }

        if (!hasContent) {
            return null;
        }

        Content content = new Content();
        content.addMediaType(MEDIA_TYPE_JSON, mediaType);
        return content;
    }

    private Object parseExample(String raw) {
        try {
            return OBJECT_MAPPER.readValue(raw, Object.class);
        } catch (JsonProcessingException ignored) {
            return raw;
        }
    }

    private Schema<?> buildSchema(Class<?> type) {
        if (type == null || type == Void.class) {
            return null;
        }

        Schema<?> schema = new Schema<>();

        // 기본 타입 및 Wrapper에 대한 매핑
        if (type == boolean.class || type == Boolean.class) {
            schema.setType("boolean");
        } else if (type == int.class || type == Integer.class || type == short.class || type == Short.class || type == byte.class || type == Byte.class) {
            schema.setType("integer");
            schema.setFormat("int32");
        } else if (type == long.class || type == Long.class) {
            schema.setType("integer");
            schema.setFormat("int64");
        } else if (type == float.class || type == Float.class) {
            schema.setType("number");
            schema.setFormat("float");
        } else if (type == double.class || type == Double.class) {
            schema.setType("number");
            schema.setFormat("double");
        } else if (type == String.class || type.isEnum()) {
            schema.setType("string");
        } else {
            // DTO 등은 컴포넌트 스키마 참조
            schema.set$ref("#/components/schemas/" + type.getSimpleName());
        }

        return schema;
    }
}
