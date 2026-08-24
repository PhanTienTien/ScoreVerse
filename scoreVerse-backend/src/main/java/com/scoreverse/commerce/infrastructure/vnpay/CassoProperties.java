package com.scoreverse.commerce.infrastructure.vnpay;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scoreverse.casso")
public class CassoProperties {

    private String secureToken = "";

    public String getSecureToken() {
        return secureToken;
    }

    public void setSecureToken(String secureToken) {
        this.secureToken = secureToken;
    }

    public boolean isConfigured() {
        return secureToken != null && !secureToken.isBlank();
    }
}
