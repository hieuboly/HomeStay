package com.homestay.account;

import com.homestay.shared.BusinessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.List;

/** Đổi ID token đã được Spring Security xác thực thành tài khoản StayNest. */
@Service
class GoogleUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {
    private final AccountService accountService;

    GoogleUserService(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) {
        OidcIdToken token = request.getIdToken();
        if (token.getEmail() == null || !Boolean.TRUE.equals(token.getEmailVerified())) {
            throw new OAuth2AuthenticationException("email_not_verified");
        }
        try {
            return new GoogleUser(accountService.loginWithGoogle(token.getSubject(), token.getEmail()), token);
        } catch (BusinessException ex) {
            throw new OAuth2AuthenticationException(new OAuth2Error("email_registered"), ex);
        } catch (DataIntegrityViolationException ex) {
            // Hai lần đăng nhập đầu tiên chạy cùng lúc; thử lại sẽ được.
            throw new OAuth2AuthenticationException(new OAuth2Error("concurrent_login"), ex);
        }
    }

    /** getName() trả về username của StayNest, vì các module khác tìm người dùng theo giá trị này. */
    private static class GoogleUser extends DefaultOidcUser {
        private final String username;

        GoogleUser(User user, OidcIdToken token) {
            super(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())), token);
            this.username = user.getUsername();
        }

        @Override
        public String getName() {
            return username;
        }
    }
}
