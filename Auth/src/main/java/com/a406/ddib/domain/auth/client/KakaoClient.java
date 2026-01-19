package com.a406.ddib.domain.auth.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import com.a406.ddib.domain.auth.client.dto.KakaoProfile;
import com.a406.ddib.domain.auth.client.dto.KakaoTokenResponse;
import com.a406.ddib.domain.auth.client.dto.KakaoUserResponse;
import com.a406.ddib.domain.auth.exception.AuthErrorCode;
import com.a406.ddib.global.config.properties.KakaoProperties;
import com.a406.ddib.global.exception.CustomException;

import reactor.core.publisher.Mono;

import java.util.Optional;

@Component
public class KakaoClient {

    private static final Logger log = LoggerFactory.getLogger(KakaoClient.class);

    private static final String TOKEN_URI = "https://kauth.kakao.com/oauth/token";
    private static final String PROFILE_URI = "https://kapi.kakao.com/v2/user/me";

    private final WebClient webClient;
    private final KakaoProperties kakaoProperties;

    public KakaoClient(WebClient webClient, KakaoProperties kakaoProperties) {
        this.webClient = webClient;
        this.kakaoProperties = kakaoProperties;
    }

    public KakaoProfile fetchProfile(String code) {
        KakaoTokenResponse tokenResponse = exchangeToken(code);
        KakaoUserResponse userResponse = requestUserProfile(tokenResponse.accessToken());

        String nickname = Optional.ofNullable(userResponse.kakaoAccount())
                .map(KakaoUserResponse.KakaoAccount::profile)
                .map(KakaoUserResponse.Profile::nickname)
                .orElse("kakao-user");

        return new KakaoProfile(String.valueOf(userResponse.id()), nickname);
    }

    private KakaoTokenResponse exchangeToken(String code) {
        try {
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "authorization_code");
            formData.add("client_id", kakaoProperties.clientId());
            formData.add("client_secret", kakaoProperties.clientSecret());
            formData.add("redirect_uri", kakaoProperties.redirectUri());
            formData.add("code", code);

            return webClient.post()
                    .uri(TOKEN_URI)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(BodyInserters.fromFormData(formData))
                    .exchangeToMono(response -> {
                        HttpStatusCode status = response.statusCode();
                        if (status.isError()) {
                            return response.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .flatMap(body -> {
                                        log.error("Kakao token error - status: {}, body: {}", status.value(), body);
                                        return Mono.error(new CustomException(AuthErrorCode.KAKAO_COMMUNICATION_ERROR));
                                    });
                        }
                        return response.bodyToMono(KakaoTokenResponse.class);
                    })
                    .block();
        } catch (org.springframework.web.reactive.function.client.WebClientResponseException ex) {
            log.error("Failed to exchange Kakao token - status: {}, body: {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            throw new CustomException(AuthErrorCode.KAKAO_COMMUNICATION_ERROR);
        } catch (Exception ex) {
            log.error("Failed to exchange Kakao token", ex);
            throw new CustomException(AuthErrorCode.KAKAO_COMMUNICATION_ERROR);
        }
    }

    private KakaoUserResponse requestUserProfile(String accessToken) {
        try {
            return webClient.get()
                    .uri(PROFILE_URI)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .exchangeToMono(response -> {
                        HttpStatusCode status = response.statusCode();
                        if (status.isError()) {
                            return response.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .flatMap(body -> {
                                        log.error("Kakao profile error - status: {}, body: {}", status.value(), body);
                                        return Mono.error(new CustomException(AuthErrorCode.KAKAO_COMMUNICATION_ERROR));
                                    });
                        }
                        return response.bodyToMono(KakaoUserResponse.class);
                    })
                    .block();
        } catch (org.springframework.web.reactive.function.client.WebClientResponseException ex) {
            log.error("Failed to fetch Kakao profile - status: {}, body: {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            throw new CustomException(AuthErrorCode.KAKAO_COMMUNICATION_ERROR);
        } catch (Exception ex) {
            log.error("Failed to fetch Kakao profile", ex);
            throw new CustomException(AuthErrorCode.KAKAO_COMMUNICATION_ERROR);
        }
    }
}
