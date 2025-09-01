package com.dsh.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.logging")
public class LoggingProperties {
    
    private boolean enabled = true;
    private boolean logRequestHeaders = true;
    private boolean logRequestBody = true;
    private boolean logResponseHeaders = true;
    // Response body logging is disabled to prevent interference with response stream
    // private boolean logResponseBody = true;
    // private int maxResponseBodyLength = 1000;
    private boolean maskSensitiveHeaders = true;
    
    // Getters and setters
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public boolean isLogRequestHeaders() {
        return logRequestHeaders;
    }
    
    public void setLogRequestHeaders(boolean logRequestHeaders) {
        this.logRequestHeaders = logRequestHeaders;
    }
    
    public boolean isLogRequestBody() {
        return logRequestBody;
    }
    
    public void setLogRequestBody(boolean logRequestBody) {
        this.logRequestBody = logRequestBody;
    }
    
    public boolean isLogResponseHeaders() {
        return logResponseHeaders;
    }
    
    public void setLogResponseHeaders(boolean logResponseHeaders) {
        this.logResponseHeaders = logResponseHeaders;
    }
    
    // Response body logging methods are disabled
    /*
    public boolean isLogResponseBody() {
        return logResponseBody;
    }
    
    public void setLogResponseBody(boolean logResponseBody) {
        this.logResponseBody = logResponseBody;
    }
    
    public int getMaxResponseBodyLength() {
        return maxResponseBodyLength;
    }
    
    public void setMaxResponseBodyLength(int maxResponseBodyLength) {
        this.maxResponseBodyLength = maxResponseBodyLength;
    }
    */
    
    public boolean isMaskSensitiveHeaders() {
        return maskSensitiveHeaders;
    }
    
    public void setMaskSensitiveHeaders(boolean maskSensitiveHeaders) {
        this.maskSensitiveHeaders = maskSensitiveHeaders;
    }
}
