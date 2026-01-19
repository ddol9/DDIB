package com.a406.ddib.gateway.global.filter;

import com.a406.ddib.gateway.global.jwt.DummyJwtTokenProvider;
import com.a406.ddib.gateway.global.filter.JwtAuthGlobalFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JwtAuthGlobalFilterTest {

	private MockMvc mvc;
	private final TraceIdFilter traceIdFilter = new TraceIdFilter();
	private final JwtAuthGlobalFilter jwtFilter = new JwtAuthGlobalFilter(new DummyJwtTokenProvider());

	@BeforeEach
	void setup() {
		mvc = MockMvcBuilders.standaloneSetup(new EchoController())
				.addFilters(traceIdFilter, jwtFilter)
				.build();
	}

	@Test
	@DisplayName("Authorization Bearer 토큰이 있으면 사용자 헤더와 Trace-Id 추가, Authorization 제거")
	void shouldInjectHeaders_whenValidTokenProvided() throws Exception {
		mvc.perform(get("/ping")
						.header("Authorization", "Bearer dummy-token")
						.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(header().string("X-User-Id", "1"))
				.andExpect(header().string("X-Username", "dummy"))
				.andExpect(header().string("X-User-Role", "USER"))
				.andExpect(header().exists("X-Trace-Id"))
				.andExpect(header().doesNotExist("Authorization"));
	}

	@Test
	@DisplayName("Authorization 헤더가 없으면 필터 스킵 (사용자 헤더 없음)")
	void shouldSkip_whenNoAuthorization() throws Exception {
		mvc.perform(get("/ping").accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("X-User-Id"))
				.andExpect(header().doesNotExist("X-Username"))
				.andExpect(header().doesNotExist("X-User-Role"))
				.andExpect(header().exists("X-Trace-Id"));
	}

	@Test
	@DisplayName("화이트리스트 경로는 JWT 필터가 스킵되어 사용자 헤더가 추가되지 않음")
	void shouldSkipWhitelist() throws Exception {
		mvc.perform(get("/api/auth/login").header("Authorization", "Bearer dummy-token"))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("X-User-Id"))
				.andExpect(header().doesNotExist("X-Username"))
				.andExpect(header().doesNotExist("X-User-Role"))
				.andExpect(header().exists("X-Trace-Id"));
	}

	@RestController
	static class EchoController {
		@GetMapping("/ping")
		@ResponseBody
		public String ping(@RequestHeader(value = "X-User-Id", required = false) String userId,
		                   @RequestHeader(value = "X-Username", required = false) String username,
		                   @RequestHeader(value = "X-User-Role", required = false) String role,
		                   @RequestHeader(value = "X-Trace-Id", required = false) String traceId,
		                   HttpServletResponse response) {
			if (userId != null) {
				assertThat(userId).isEqualTo("1");
			}
			if (traceId != null) {
				response.setHeader("X-Trace-Id", traceId);
			}
			if (userId != null) {
				response.setHeader("X-User-Id", userId);
			}
			if (username != null) {
				response.setHeader("X-Username", username);
			}
			if (role != null) {
				response.setHeader("X-User-Role", role);
			}
			return "pong";
		}

		@GetMapping("/api/auth/login")
		@ResponseBody
		public String login(@RequestHeader(value = "X-Trace-Id", required = false) String traceId,
		                    HttpServletResponse response) {
			if (traceId != null) {
				response.setHeader("X-Trace-Id", traceId);
			}
			return "login";
		}
	}
}
