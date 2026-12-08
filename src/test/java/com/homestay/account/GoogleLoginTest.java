package com.homestay.account;

import com.homestay.BookingTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Chạy trọn luồng OAuth, chỉ giả lập phần Google đổi code lấy ID token. */
@AutoConfigureMockMvc
@TestPropertySource(properties = {"app.google.client-id=test-client", "app.google.client-secret=test-secret"})
class GoogleLoginTest extends BookingTestBase {
    private static Map<String, Object> claims;

    @Autowired MockMvc mvc;

    @Test
    void firstLoginCreatesAccountAndLaterLoginsReuseIt() throws Exception {
        MockHttpSession session = new MockHttpSession();
        login(session, "123", "Guest@Gmail.com", true, "/");
        mvc.perform(get("/profile").session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("guest@gmail.com")));

        // Đổi email bên Google vẫn là cùng một tài khoản.
        login(new MockHttpSession(), "123", "renamed@gmail.com", true, "/");
        assertThat(googleAccounts()).isEqualTo(1);
    }

    @Test
    void returnsToRequestedPageAfterLogin() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/profile").session(session)).andExpect(redirectedUrl("/login"));
        login(session, "123", "guest@gmail.com", true, "http://localhost/profile?continue");
    }

    @Test
    void doesNotTakeOverPasswordAccountOrAcceptUnverifiedEmail() throws Exception {
        login(new MockHttpSession(), "456", "Alice@test.vn", true, "/login?emailRegistered");
        login(new MockHttpSession(), "789", "new@test.vn", false, "/login?googleError");
        assertThat(googleAccounts()).isZero();
        mvc.perform(get("/login?emailRegistered"))
            .andExpect(content().string(containsString("đã được đăng ký bằng mật khẩu")))
            .andExpect(content().string(containsString("/oauth2/authorization/google")));
    }

    private int googleAccounts() {
        return jdbc.queryForObject("select count(*) from users where google_id is not null", Integer.class);
    }

    private void login(MockHttpSession session, String sub, String email, boolean verified, String expectedUrl)
            throws Exception {
        String location = mvc.perform(get("/oauth2/authorization/google").session(session))
            .andReturn().getResponse().getRedirectedUrl();
        assertThat(location).startsWith("https://accounts.google.com/")
            .contains("prompt=select_account")
            .contains("redirect_uri=http://localhost:8080/login/oauth2/code/google");
        claims = Map.of("iss", "https://accounts.google.com", "sub", sub, "aud", "test-client",
            "nonce", param(location, "nonce"), "email", email, "email_verified", verified);
        mvc.perform(get("/login/oauth2/code/google").session(session)
                .with(request -> {
                    request.setServerPort(8080);
                    return request;
                })
                .queryParam("code", "x").queryParam("state", param(location, "state")))
            .andExpect(redirectedUrl(expectedUrl));
    }

    private static String param(String url, String name) {
        return URLDecoder.decode(UriComponentsBuilder.fromUriString(url).build().getQueryParams().getFirst(name),
            StandardCharsets.UTF_8);
    }

    @TestConfiguration
    static class FakeGoogle {
        @Bean
        OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient() {
            return request -> OAuth2AccessTokenResponse.withToken("x")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(60)
                .additionalParameters(Map.of("id_token", "x")).build();
        }

        @Bean
        JwtDecoderFactory<ClientRegistration> jwtDecoderFactory() {
            return registration -> token -> new Jwt(token, Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "RS256"), claims);
        }
    }
}
