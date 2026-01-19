package com.a406.ddib.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

        @Bean
        public OpenAPI authOpenAPI() {
                String bearerScheme = "BearerAuth";
                return new OpenAPI()
                                .info(new Info()
                                                .title("SSAFAMINE Auth API")
                                                .description("카카오/게스트 로그인, JWT 발급 및 재발급 API 명세")
                                                .version("1.0.0"))
                                .addSecurityItem(new SecurityRequirement().addList(bearerScheme))
                                .components(new Components()
                                                .addSecuritySchemes(bearerScheme, new SecurityScheme()
                                                                .name(bearerScheme)
                                                                .type(SecurityScheme.Type.HTTP)
                                                                .scheme("bearer")
                                                                .bearerFormat("JWT")));
        }
}
