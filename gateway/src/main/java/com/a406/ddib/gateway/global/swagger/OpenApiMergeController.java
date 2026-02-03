package com.a406.ddib.gateway.global.swagger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Slf4j
@RestController
public class OpenApiMergeController {

    private final WebClient webClient = WebClient.create("http://localhost:8080");
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${swagger.server-url}")
    private String serverUrl;

    private final List<String> apiDocs = List.of(
            "/api/auth/v3/api-docs",
            "/api/users/v3/api-docs",
            "/api/payments/v3/api-docs",
            "/api/swap/v3/api-docs",
            "/api/reservations/v3/api-docs",
            "/api/ticketing/v3/api-docs",
            "/api/queue/v3/api-docs",
            "/api/realtime/v3/api-docs"
    );

    @GetMapping(value = "/merged-api-docs", produces = "application/json")
    public Mono<String> merged() {

        // 살아있는 아무 서비스 하나를 베이스로 사용 (보통 auth)
        return fetchSafe("/api/auth/v3/api-docs")
                .flatMap(base -> {

                    ObjectNode merged = (ObjectNode) base.deepCopy();

                    return Flux.fromIterable(apiDocs)
                            .filter(path -> !path.contains("auth"))
                            .flatMap(this::fetchSafe)
                            .doOnNext(json -> mergeInto(merged, json))
                            .then(Mono.fromCallable(() -> {
                                fixServers(merged);
                                applyGatewaySwaggerMeta(merged);
                                return mapper.writeValueAsString(merged);
                            }));
                });
    }

    private Mono<JsonNode> fetchSafe(String path) {
        return webClient.get()
                .uri(path)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(2))
                .flatMap(json ->
                        Mono.fromCallable(() -> mapper.readTree(json))
                )
                .doOnError(e -> log.warn("Swagger load 실패: {}", path))
                .onErrorResume(e -> Mono.empty());
    }

    private void mergeInto(ObjectNode target, JsonNode source) {

        // target paths 보장 생성
        ObjectNode targetPaths = (ObjectNode) target.with("paths");
        ObjectNode sourcePaths = (ObjectNode) source.get("paths");

        sourcePaths.fieldNames().forEachRemaining(field ->
                targetPaths.set(field, sourcePaths.get(field))
        );

        // target schemas 보장 생성
        ObjectNode targetSchemas = (ObjectNode) target
                .with("components")
                .with("schemas");

        JsonNode sourceSchemas = source.at("/components/schemas");
        sourceSchemas.fieldNames().forEachRemaining(field ->
                targetSchemas.set(field, sourceSchemas.get(field))
        );

        // securitySchemes
        ObjectNode targetSec = (ObjectNode) target
                .with("components")
                .with("securitySchemes");

        JsonNode sourceSec = source.at("/components/securitySchemes");
        sourceSec.fieldNames().forEachRemaining(field ->
                targetSec.set(field, sourceSec.get(field))
        );
    }

    private void fixServers(ObjectNode merged) {
        // 기존 servers 완전 제거
        merged.remove("servers");

        ArrayNode servers = mapper.createArrayNode();
        ObjectNode server = mapper.createObjectNode();

        server.put("url", serverUrl); // ex) http://localhost:8080 or https://ddib.store
        servers.add(server);

        merged.set("servers", servers);
    }
    private void applyGatewaySwaggerMeta(ObjectNode merged) {

        ObjectNode info = mapper.createObjectNode();
        info.put("title", "DDIB API");
        info.put("description", "DDIB API 명세서");
        info.put("version", "1.0.0");
        merged.set("info", info);

        ObjectNode securitySchemes = merged
                .with("components")
                .with("securitySchemes");

        ObjectNode jwt = mapper.createObjectNode();
        jwt.put("type", "http");
        jwt.put("scheme", "bearer");
        jwt.put("bearerFormat", "JWT");

        securitySchemes.set("userJWT", jwt);

        // 3️⃣ 전역 Security 적용
        ArrayNode security = mapper.createArrayNode();
        ObjectNode secItem = mapper.createObjectNode();
        secItem.set("userJWT", mapper.createArrayNode());
        security.add(secItem);

        merged.set("security", security);
    }

}
