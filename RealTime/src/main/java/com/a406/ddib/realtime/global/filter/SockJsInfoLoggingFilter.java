package com.a406.ddib.realtime.global.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Logs SockJS info endpoint hits to verify how paths arrive through the gateway.
 */
@Slf4j
@Component
public class SockJsInfoLoggingFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // Log only SockJS info calls like /ws/info or /api/realtime/ws/info
        return path == null
                || !path.endsWith("/info")
                || !(path.startsWith("/ws") || path.startsWith("/api/realtime/ws"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String query = request.getQueryString();
        log.info("SockJS info request: method={}, uri={}{}", request.getMethod(),
                request.getRequestURI(), query == null ? "" : "?" + query);
        filterChain.doFilter(request, response);
    }
}
