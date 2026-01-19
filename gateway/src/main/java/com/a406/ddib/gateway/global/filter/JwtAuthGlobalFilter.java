package com.a406.ddib.gateway.global.filter;

import com.a406.ddib.gateway.global.jwt.JwtPayload;
import com.a406.ddib.gateway.global.jwt.JwtTokenProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Global filter for gateway requests:
 * - Resolve and validate JWT
 * - Decode payload (userId, username, role, tokenType, tokenId, expiresAt)
 * - Inject standardized headers for downstream services
 * - Do not forward the Authorization header
 * If a request does not match configured matchers or token is absent/invalid, it passes through untouched.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class JwtAuthGlobalFilter extends OncePerRequestFilter {

	private static final String HDR_USER_ID = "X-User-Id";
	private static final String HDR_USERNAME = "X-Username";
	private static final String HDR_USER_ROLE = "X-User-Role";
	private static final List<String> WHITELIST_PATTERNS = List.of(
			"/api/auth/**",
			"/actuator/**"
	);
	private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

	private final JwtTokenProvider tokenProvider;
	private List<RequestMatcher> matchers = Collections.emptyList();

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		if (isWhitelisted(request) || !shouldProcess(request)) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = tokenProvider.resolveFromAuthorization(request.getHeader("Authorization"));
		if (!StringUtils.hasText(token)) {
			filterChain.doFilter(request, response);
			return;
		}

		if (!tokenProvider.validate(token)) {
			writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "유효하지 않은 토큰입니다.");
			return;
		}

		JwtPayload payload = tokenProvider.parse(token);
		if (payload == null) {
			writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "토큰을 파싱할 수 없습니다.");
			return;
		}

		Map<String, String> extraHeaders = new HashMap<>();
		putIfNotNull(extraHeaders, HDR_USER_ID, payload.userId());
		putIfNotNull(extraHeaders, HDR_USERNAME, payload.username());
		putIfNotNull(extraHeaders, HDR_USER_ROLE, payload.role());

		Set<String> headersToRemove = new HashSet<>();
		headersToRemove.add("authorization");

		MutatingHeaderRequestWrapper wrapped = new MutatingHeaderRequestWrapper(request, extraHeaders, headersToRemove);
		filterChain.doFilter(wrapped, response);
	}

	private void writeError(HttpServletResponse response, int status, String code, String message) throws IOException {
		HttpServletResponseWrapper wrapper = new HttpServletResponseWrapper(response);
		wrapper.setStatus(status);
		wrapper.setHeader("Content-Type", "application/json");
		String body = "{\"statusCode\":" + status + ",\"errorCode\":\"" + code + "\",\"message\":\"" + message + "\"}";
		wrapper.getWriter().write(body);
	}

	private boolean isWhitelisted(HttpServletRequest request) {
		String uri = request.getRequestURI();
		return WHITELIST_PATTERNS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, uri));
	}

	private boolean shouldProcess(HttpServletRequest request) {
		List<RequestMatcher> configuredMatchers = matchers == null ? Collections.emptyList() : matchers;
		if (configuredMatchers.isEmpty()) {
			return true;
		}
		return configuredMatchers.stream().anyMatch(matcher -> matcher.matches(request));
	}

	private static void putIfNotNull(Map<String, String> target, String key, Object value) {
		if (value != null) {
			target.put(key, String.valueOf(value));
		}
	}

	private static class MutatingHeaderRequestWrapper extends HttpServletRequestWrapper {
		private final Map<String, String> extraHeaders;
		private final Set<String> headersToRemoveLowerCase;

		MutatingHeaderRequestWrapper(HttpServletRequest request, Map<String, String> extraHeaders, Set<String> headersToRemove) {
			super(request);
			this.extraHeaders = extraHeaders != null ? extraHeaders : Collections.emptyMap();
			this.headersToRemoveLowerCase = headersToRemove != null
					? headersToRemove.stream().map(h -> h.toLowerCase()).collect(Collectors.toSet())
					: Collections.emptySet();
		}

		@Override
		public String getHeader(String name) {
			if (name != null && headersToRemoveLowerCase.contains(name.toLowerCase())) {
				return null;
			}
			if (extraHeaders.containsKey(name)) {
				return extraHeaders.get(name);
			}
			return super.getHeader(name);
		}

		@Override
		public Enumeration<String> getHeaders(String name) {
			if (name != null && headersToRemoveLowerCase.contains(name.toLowerCase())) {
				return Collections.emptyEnumeration();
			}
			if (extraHeaders.containsKey(name)) {
				return Collections.enumeration(Collections.singletonList(extraHeaders.get(name)));
			}
			return super.getHeaders(name);
		}

		@Override
		public Enumeration<String> getHeaderNames() {
			Set<String> names = new HashSet<>();
			Enumeration<String> original = super.getHeaderNames();
			while (original.hasMoreElements()) {
				String next = original.nextElement();
				if (!headersToRemoveLowerCase.contains(next.toLowerCase())) {
					names.add(next);
				}
			}
			names.addAll(extraHeaders.keySet());
			return Collections.enumeration(names);
		}
	}
}
