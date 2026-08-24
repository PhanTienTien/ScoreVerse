package com.scoreverse.commerce.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Shape of Casso's webhook POST body. Based on Casso's commonly-documented
 * v2 payload — verify against the real payload once a live Casso account
 * exists; unknown fields are ignored so extra/renamed fields don't break
 * parsing, only the ones we actually read ({@code description}/{@code
 * amount} in {@link CassoTransaction}) need to match.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CassoWebhookPayload(int error, List<CassoTransaction> data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CassoTransaction(String description, Long amount) {
    }
}
