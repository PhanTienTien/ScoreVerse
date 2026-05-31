package com.scoreverse.commerce.application;

import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.security.AuthenticatedUser;
import com.scoreverse.identity.security.SecurityContextHelper;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CommerceAuth {

    private final SecurityContextHelper securityContextHelper;

    public CommerceAuth(SecurityContextHelper securityContextHelper) {
        this.securityContextHelper = securityContextHelper;
    }

    public UUID requireUserId() {
        return securityContextHelper.requireUserId();
    }

    public UserEntity requireUser() {
        return securityContextHelper.requireUser();
    }

    public AuthenticatedUser requirePrincipal() {
        return securityContextHelper.requirePrincipal();
    }

    public UserRole requireRole() {
        return requirePrincipal().getRole();
    }
}
