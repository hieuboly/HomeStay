package com.homestay.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.util.Assert;

/** Chỉ bật đăng nhập Google khi đã cấu hình client-id. */
@Configuration
@ConditionalOnExpression("!'${app.google.client-id:}'.isBlank()")
class GoogleLoginConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.google.client-id}") String clientId,
            @Value("${app.google.client-secret:}") String clientSecret,
            @Value("${app.base-url}") String baseUrl) {
        Assert.hasText(clientSecret, "Thiếu HOMESTAY_GOOGLE_CLIENT_SECRET");
        return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GOOGLE.getBuilder("google")
            .clientId(clientId)
            .clientSecret(clientSecret)
            .redirectUri(baseUrl + "/login/oauth2/code/google")
            .scope("openid", "email")
            .build());
    }
}
