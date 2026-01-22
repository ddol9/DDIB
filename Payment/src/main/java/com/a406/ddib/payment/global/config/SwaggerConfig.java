package com.a406.ddib.payment.global.config;

import com.a406.ddib.payment.global.docs.config.ErrorCodeDocs;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("DDIB Payment API")
				.description("DDIB 결제 서버 API 명세서\n\n" + ErrorCodeDocs.MARKDOWN)
				.version("1.0.0"));
	}
}
