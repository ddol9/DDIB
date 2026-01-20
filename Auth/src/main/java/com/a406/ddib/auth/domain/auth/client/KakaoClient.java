package com.a406.ddib.auth.domain.auth.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import com.a406.ddib.auth.domain.auth.client.dto.KakaoProfile;
import com.a406.ddib.auth.domain.auth.dto.KakaoTokenResponse;
import com.a406.ddib.auth.domain.auth.dto.KakaoUserResponse;
import com.a406.ddib.auth.global.config.properties.KakaoProperties;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.exception.ErrorCode;

import reactor.core.publisher.Mono;

/**
 * 카카오 인증 코드를 이용해 사용자 프로필 정보를 통합 조회한다.
 * @param code 카카오로부터 발급받은 Authorization Code
 * @return 서비스 내부에서 사용하는 규격화된 {@link KakaoProfile} 객체
 * @throws CustomException 카카오 서버와의 통신 실패 시 발생
 */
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

    /**
     * 카카오 인증 코드를 이용해 사용자 프로필 정보를 통합 조회한다.
     * @param code 카카오로부터 발급받은 Authorization Code
     * @return 서비스 내부에서 사용하는 규격화된 {@link KakaoProfile} 객체
     * @throws CustomException 카카오 서버와의 통신 실패 시 발생
     */
    public KakaoProfile fetchProfile(String code) {
        KakaoTokenResponse tokenResponse = exchangeToken(code);
        KakaoUserResponse userResponse = requestUserProfile(tokenResponse.accessToken());

        String nickname = Optional.ofNullable(userResponse.kakaoAccount())
                .map(KakaoUserResponse.KakaoAccount::profile)
                .map(KakaoUserResponse.Profile::nickname)
                .orElse("kakao-user");

        return new KakaoProfile(userResponse.userId(), nickname, userResponse.kakaoAccount().email());
    }

    /**
     * 인증 코드를 카카오 토큰(Access Token)으로 교환한다.
     * @param code Authorization Code
     * @return 카카오 토큰 응답 객체
     */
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
                                        return Mono.<KakaoTokenResponse>error(new CustomException(ErrorCode.KAKAO_COMMUNICATION_ERROR));
                                    });
                        }
                        return response.bodyToMono(KakaoTokenResponse.class);
                    })
                    .block();
        } catch (org.springframework.web.reactive.function.client.WebClientResponseException ex) {
            log.error("Failed to exchange Kakao token - status: {}, body: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new CustomException(ErrorCode.KAKAO_COMMUNICATION_ERROR);
        } catch (Exception ex) {
            log.error("Failed to exchange Kakao token", ex);
            throw new CustomException(ErrorCode.KAKAO_COMMUNICATION_ERROR);
        }
    }

    /**
     * 발급받은 Access Token을 사용하여 카카오 사용자 정보를 요청한다.
     * * @param accessToken 카카오 Access Token
     * @return 카카오 사용자 정보 응답 객체
     */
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
                                        return Mono.<KakaoUserResponse>error(new CustomException(ErrorCode.KAKAO_COMMUNICATION_ERROR));
                                    });
                        }
                        return response.bodyToMono(KakaoUserResponse.class);
                    })
                    .block();
        } catch (org.springframework.web.reactive.function.client.WebClientResponseException ex) {
            log.error("Failed to fetch Kakao profile - status: {}, body: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new CustomException(ErrorCode.KAKAO_COMMUNICATION_ERROR);
        } catch (Exception ex) {
            log.error("Failed to fetch Kakao profile", ex);
            throw new CustomException(ErrorCode.KAKAO_COMMUNICATION_ERROR);
        }
    }
    public String getLoginUrl() {
        String redirect = URLEncoder.encode(kakaoProperties.redirectUri(), StandardCharsets.UTF_8);
        return "https://kauth.kakao.com/oauth/authorize"
                + "?client_id=" + kakaoProperties.clientId()
                + "&redirect_uri=" + redirect
                + "&response_type=code";
    }
}
