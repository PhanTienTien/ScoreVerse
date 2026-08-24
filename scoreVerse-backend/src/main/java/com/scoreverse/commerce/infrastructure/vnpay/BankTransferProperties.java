package com.scoreverse.commerce.infrastructure.vnpay;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scoreverse.bank-transfer")
public class BankTransferProperties {

    private String bankBin = "";
    private String accountNo = "";
    private String accountName = "";

    public String getBankBin() {
        return bankBin;
    }

    public void setBankBin(String bankBin) {
        this.bankBin = bankBin;
    }

    public String getAccountNo() {
        return accountNo;
    }

    public void setAccountNo(String accountNo) {
        this.accountNo = accountNo;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public boolean isConfigured() {
        return bankBin != null && !bankBin.isBlank() && accountNo != null && !accountNo.isBlank();
    }
}
