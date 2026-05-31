package com.scoreverse.common.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scoreverse.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;
    private int authCapacity = 10;
    private int streamCapacity = 30;
    private int downloadCapacity = 5;
    private int ipnCapacity = 20;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getAuthCapacity() {
        return authCapacity;
    }

    public void setAuthCapacity(int authCapacity) {
        this.authCapacity = authCapacity;
    }

    public int getStreamCapacity() {
        return streamCapacity;
    }

    public void setStreamCapacity(int streamCapacity) {
        this.streamCapacity = streamCapacity;
    }

    public int getDownloadCapacity() {
        return downloadCapacity;
    }

    public void setDownloadCapacity(int downloadCapacity) {
        this.downloadCapacity = downloadCapacity;
    }

    public int getIpnCapacity() {
        return ipnCapacity;
    }

    public void setIpnCapacity(int ipnCapacity) {
        this.ipnCapacity = ipnCapacity;
    }
}
