package com.a406.ddib.gateway.global.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ensures every request carries a trace identifier header.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class TraceIdFilter extends OncePerRequestFilter {

	private static final String HDR_TRACE_ID = "X-Trace-Id";

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String traceId = request.getHeader(HDR_TRACE_ID);
		if (!StringUtils.hasText(traceId)) {
			traceId = UUID.randomUUID().toString();
		}

		Map<String, String> extraHeaders = new HashMap<>();
		extraHeaders.put(HDR_TRACE_ID, traceId);

		TraceHeaderRequestWrapper wrapped = new TraceHeaderRequestWrapper(request, extraHeaders);
		filterChain.doFilter(wrapped, response);
	}

	private static class TraceHeaderRequestWrapper extends HttpServletRequestWrapper {
		private final Map<String, String> extraHeaders;

		TraceHeaderRequestWrapper(HttpServletRequest request, Map<String, String> extraHeaders) {
			super(request);
			this.extraHeaders = extraHeaders != null ? extraHeaders : Collections.emptyMap();
		}

		@Override
		public String getHeader(String name) {
			if (extraHeaders.containsKey(name)) {
				return extraHeaders.get(name);
			}
			return super.getHeader(name);
		}

		@Override
		public Enumeration<String> getHeaders(String name) {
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
				names.add(original.nextElement());
			}
			names.addAll(extraHeaders.keySet());
			return Collections.enumeration(names);
		}
	}
}
