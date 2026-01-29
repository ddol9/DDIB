package com.a406.ddib.auth.domain.auth.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.a406.ddib.auth.domain.auth.dto.LoginTokenResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import com.a406.ddib.auth.domain.auth.client.dto.GoogleProfile;
import com.a406.ddib.auth.domain.auth.dto.GoogleUserResponse;
import com.a406.ddib.auth.global.config.properties.GoogleProperties;
import com.a406.ddib.auth.domain.auth.exception.AuthErrorCode;
import com.a406.ddib.auth.global.exception.CustomException;

import reactor.core.publisher.Mono;

@Component
public class GoogleClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleClient.class);

    private static final String TOKEN_URI = "https://oauth2.googleapis.com/token";
    private static final String PROFILE_URI = "https://www.googleapis.com/oauth2/v3/userinfo";

    private final WebClient webClient;
    private final GoogleProperties googleProperties;

    public GoogleClient(WebClient webClient, GoogleProperties googleProperties) {
        this.webClient = webClient;
        this.googleProperties = googleProperties;
    }

    /**
     * 구글 인증 코드를 이용해 사용자 프로필 정보를 조회한다.
     */
    public GoogleProfile fetchProfile(String code) {
        LoginTokenResponse tokenResponse = exchangeToken(code);
        GoogleUserResponse userResponse = requestUserProfile(tokenResponse.accessToken());

        return new GoogleProfile(
                userResponse.sub(),
                userResponse.name()
        );
    }

    /**
     * 인증 코드를 구글 Access Token으로 교환한다.
     */
    private LoginTokenResponse exchangeToken(String code) {
        try {
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "authorization_code");
            formData.add("client_id", googleProperties.clientId());
            formData.add("client_secret", googleProperties.clientSecret());
            formData.add("redirect_uri", googleProperties.redirectUri());
            formData.add("code", code);

            return webClient.post()
                    .uri(TOKEN_URI)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(BodyInserters.fromFormData(formData))
                    .exchangeToMono(response -> {
                        if (response.statusCode().isError()) {
                            return response.bodyToMono(String.class)
                                    .flatMap(body -> {
                                        log.error("Google token error - status: {}, body: {}", response.statusCode(), body);
                                        return Mono.error(new CustomException(AuthErrorCode.GOOGLE_COMMUNICATION_ERROR));
                                    });
                        }
                        return response.bodyToMono(LoginTokenResponse.class);
                    })
                    .block();
        } catch (Exception ex) {
            log.error("Failed to exchange Google token", ex);
            throw new CustomException(AuthErrorCode.GOOGLE_COMMUNICATION_ERROR);
        }
    }

    /**
     * Access Token을 사용하여 구글 사용자 정보를 요청한다.
     */
    private GoogleUserResponse requestUserProfile(String accessToken) {
        try {
            return webClient.get()
                    .uri(PROFILE_URI)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .exchangeToMono(response -> {
                        if (response.statusCode().isError()) {
                            return response.bodyToMono(String.class)
                                    .flatMap(body -> {
                                        log.error("Google profile error - status: {}, body: {}", response.statusCode(), body);
                                        return Mono.error(new CustomException(AuthErrorCode.GOOGLE_COMMUNICATION_ERROR));
                                    });
                        }
                        return response.bodyToMono(GoogleUserResponse.class);
                    })
                    .block();
        } catch (Exception ex) {
            log.error("Failed to fetch Google profile", ex);
            throw new CustomException(AuthErrorCode.GOOGLE_COMMUNICATION_ERROR);
        }
    }
    public String getLoginUrl() {
        String redirect = URLEncoder.encode(googleProperties.redirectUri(), StandardCharsets.UTF_8);
        String scope = URLEncoder.encode("openid profile email", StandardCharsets.UTF_8);

        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + googleProperties.clientId()
                + "&redirect_uri=" + redirect
                + "&response_type=code"
                + "&scope=" + scope;
    }
}
