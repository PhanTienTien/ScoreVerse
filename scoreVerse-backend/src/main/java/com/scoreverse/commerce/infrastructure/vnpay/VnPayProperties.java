package com.scoreverse.commerce.infrastructure.vnpay;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scoreverse.vnpay")
public class VnPayProperties {

    private String tmnCode = "";
    private String hashSecret = "";
    private String payUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    private String returnUrl = "http://localhost:8080/api/v1/payments/vnpay/return";
    private String frontendReturnBase = "http://localhost:3000/checkout/result";
    private String version = "2.1.0";
    private String command = "pay";
    private String locale = "vn";
    private String currency = "VND";
    private boolean devPaymentEnabled = true;

    public String getTmnCode() {
        return tmnCode;
    }

    public void setTmnCode(String tmnCode) {
        this.tmnCode = tmnCode;
    }

    public String getHashSecret() {
        return hashSecret;
    }

    public void setHashSecret(String hashSecret) {
        this.hashSecret = hashSecret;
    }

    public String getPayUrl() {
        return payUrl;
    }

    public void setPayUrl(String payUrl) {
        this.payUrl = payUrl;
    }

    public String getReturnUrl() {
        return returnUrl;
    }

    public void setReturnUrl(String returnUrl) {
        this.returnUrl = returnUrl;
    }

    public String getFrontendReturnBase() {
        return frontendReturnBase;
    }

    public void setFrontendReturnBase(String frontendReturnBase) {
        this.frontendReturnBase = frontendReturnBase;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public boolean isConfigured() {
        return tmnCode != null && !tmnCode.isBlank() && hashSecret != null && !hashSecret.isBlank();
    }

    public boolean isDevPaymentEnabled() {
        return devPaymentEnabled;
    }

    public void setDevPaymentEnabled(boolean devPaymentEnabled) {
        this.devPaymentEnabled = devPaymentEnabled;
    }
}
