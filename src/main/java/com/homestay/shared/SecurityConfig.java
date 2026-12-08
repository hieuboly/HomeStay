package com.homestay.shared;

import jakarta.servlet.DispatcherType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   ObjectProvider<ClientRegistrationRepository> googleClient) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/", "/homestays", "/homestays/**", "/rooms/**", "/register", "/login", "/css/**", "/js/**", "/images/**", "/favicon.ico", "/.well-known/**",
                    "/payments/vnpay/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(new LoginSuccessHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .permitAll());

        // Chỉ có khi đã cấu hình Google (xem GoogleLoginConfig trong module account).
        ClientRegistrationRepository clients = googleClient.getIfAvailable();
        if (clients != null) {
            // Luôn hiện trang chọn tài khoản, để người có nhiều Gmail chọn đúng cái cần dùng.
            var resolver = new DefaultOAuth2AuthorizationRequestResolver(clients, "/oauth2/authorization");
            resolver.setAuthorizationRequestCustomizer(request -> request
                .additionalParameters(params -> params.put("prompt", "select_account")));
            http.oauth2Login(oauth -> oauth
                .loginPage("/login")
                .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(resolver))
                .successHandler(new LoginSuccessHandler())
                .failureHandler(googleFailureHandler()));
        }
        return http.build();
    }

    private static AuthenticationFailureHandler googleFailureHandler() {
        return (request, response, exception) -> {
            log.warn("Đăng nhập Google thất bại: {}", exception.toString());
            boolean emailRegistered = exception instanceof OAuth2AuthenticationException oauth
                && "email_registered".equals(oauth.getError().getErrorCode());
            response.sendRedirect(request.getContextPath() + "/login?"
                + (emailRegistered ? "emailRegistered" : "googleError"));
        };
    }
}
