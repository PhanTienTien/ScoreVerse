package com.scoreverse.identity.api;

import com.scoreverse.identity.api.dto.UserProfileResponse;
import com.scoreverse.identity.application.AuthService;
import com.scoreverse.identity.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class MeController {

    private final AuthService authService;

    public MeController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    UserProfileResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return UserProfileResponse.from(authService.getUser(principal.getId()));
    }
}
