package com.a406.ddib.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.a406.ddib.domain.auth.exception.AuthErrorCode;
import com.a406.ddib.global.exception.CustomException;
import com.a406.ddib.global.exception.ErrorResponse;
import com.a406.ddib.global.jwt.JwtPayload;
import com.a406.ddib.global.jwt.JwtTokenProvider;
import com.a406.ddib.global.jwt.JwtTokenType;
import com.a406.ddib.global.token.TokenStore;

import java.io.IOException;
import java.time.LocalDateTime;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenStore tokenStore;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider, TokenStore tokenStore) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenStore = tokenStore;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            JwtPayload payload = jwtTokenProvider.parseToken(token);
            if (payload.tokenType() != JwtTokenType.ACCESS) {
                throw new CustomException(AuthErrorCode.INVALID_TOKEN);
            }

            if (tokenStore.isBlacklisted(payload.tokenId())) {
                throw new CustomException(AuthErrorCode.INVALID_TOKEN);
            }

            AuthPrincipal principal = new AuthPrincipal(payload.userId(), payload.nickname(), payload.userType());
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(principal,
                    null, null);
            authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        } catch (CustomException ex) {
            SecurityContextHolder.clearContext();
            writeError(response, request.getRequestURI(), ex);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, String path, CustomException ex) throws IOException {
        ErrorResponse body = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(ex.getErrorCode().getStatus())
                .errorCode(ex.getErrorCode().getCode())
                .message(ex.getMessage())
                .path(path)
                .build();
        response.setStatus(ex.getErrorCode().getStatus());
        response.setContentType("application/json");
        response.getWriter().write("""
                {
                  "timestamp": "%s",
                  "statusCode": %d,
                  "errorCode": "%s",
                  "message": "%s",
                  "path": "%s"
                }
                """.formatted(
                body.getTimestamp(),
                body.getStatusCode(),
                body.getErrorCode(),
                body.getMessage(),
                body.getPath()));
    }
}
