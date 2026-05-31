package com.scoreverse.identity.api;

import com.scoreverse.identity.api.dto.LoginRequest;
import com.scoreverse.identity.api.dto.RefreshRequest;
import com.scoreverse.identity.api.dto.RegisterRequest;
import com.scoreverse.identity.api.dto.TokenResponse;
import com.scoreverse.identity.application.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    TokenResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        return TokenResponse.from(authService.register(
                request.email(),
                request.password(),
                httpRequest.getHeader("User-Agent")
        ));
    }

    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return TokenResponse.from(authService.login(
                request.email(),
                request.password(),
                httpRequest.getHeader("User-Agent")
        ));
    }

    @PostMapping("/refresh")
    TokenResponse refresh(@Valid @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
        return TokenResponse.from(authService.refresh(
                request.refreshToken(),
                httpRequest.getHeader("User-Agent")
        ));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestBody(required = false) RefreshRequest request) {
        String refreshToken = request != null ? request.refreshToken() : null;
        authService.logout(refreshToken);
    }
}
