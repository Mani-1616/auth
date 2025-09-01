package com.dsh.auth.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Collections;
import java.util.Enumeration;
import java.util.stream.Collectors;

@Component
public class LoggingInterceptor implements HandlerInterceptor {
    
    private static final Logger logger = LoggerFactory.getLogger(LoggingInterceptor.class);
    
    @Autowired
    private LoggingProperties loggingProperties;
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!loggingProperties.isEnabled()) {
            return true;
        }
        
        long startTime = System.currentTimeMillis();
        request.setAttribute("startTime", startTime);
        
        String requestId = java.util.UUID.randomUUID().toString();
        request.setAttribute("requestId", requestId);
        
        StringBuilder logMessage = new StringBuilder();
        logMessage.append("\n=== REQUEST START [").append(requestId).append("] ===\n");
        logMessage.append("Method: ").append(request.getMethod()).append("\n");
        logMessage.append("URI: ").append(request.getRequestURI()).append("\n");
        logMessage.append("Query String: ").append(request.getQueryString() != null ? request.getQueryString() : "N/A").append("\n");
        logMessage.append("Remote Address: ").append(request.getRemoteAddr()).append("\n");
        logMessage.append("User Agent: ").append(request.getHeader("User-Agent")).append("\n");
        
        // Log headers
        if (loggingProperties.isLogRequestHeaders()) {
            logMessage.append("Headers:\n");
            Enumeration<String> headerNames = request.getHeaderNames();
            while (headerNames.hasMoreElements()) {
                String headerName = headerNames.nextElement();
                String headerValue = request.getHeader(headerName);
                // Mask sensitive headers
                if (loggingProperties.isMaskSensitiveHeaders() && 
                    (headerName.toLowerCase().contains("authorization") || 
                     headerName.toLowerCase().contains("password") ||
                     headerName.toLowerCase().contains("token"))) {
                    headerValue = "***MASKED***";
                }
                logMessage.append("  ").append(headerName).append(": ").append(headerValue).append("\n");
            }
        }
        
        // Log request body for POST/PUT requests
        if (loggingProperties.isLogRequestBody() && 
            ("POST".equals(request.getMethod()) || "PUT".equals(request.getMethod()) || "PATCH".equals(request.getMethod()))) {
            try {
                String requestBody = getRequestBody(request);
                if (requestBody != null && !requestBody.isEmpty()) {
                    logMessage.append("Request Body:\n").append(requestBody).append("\n");
                }
            } catch (Exception e) {
                logMessage.append("Request Body: [Error reading body: ").append(e.getMessage()).append("]\n");
            }
        }
        
        logMessage.append("=== REQUEST END [").append(requestId).append("] ===");
        logger.info(logMessage.toString());
        
        return true;
    }
    
    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
        // This method is called after the handler is executed but before the view is rendered
        // We'll handle response logging in afterCompletion
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        if (!loggingProperties.isEnabled()) {
            return;
        }
        
        long startTime = (Long) request.getAttribute("startTime");
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        String requestId = (String) request.getAttribute("requestId");
        
        StringBuilder logMessage = new StringBuilder();
        logMessage.append("\n=== RESPONSE START [").append(requestId).append("] ===\n");
        logMessage.append("Status: ").append(response.getStatus()).append("\n");
        logMessage.append("Duration: ").append(duration).append("ms\n");
        
        // Log response headers
        if (loggingProperties.isLogResponseHeaders()) {
            logMessage.append("Response Headers:\n");
            response.getHeaderNames().forEach(headerName -> {
                String headerValue = response.getHeader(headerName);
                logMessage.append("  ").append(headerName).append(": ").append(headerValue).append("\n");
            });
        }
        
        // Note: Response body logging is disabled to prevent interference with response stream
        // Response body logging can be implemented using a more complex approach if needed
        
        if (ex != null) {
            logMessage.append("Exception: ").append(ex.getClass().getSimpleName()).append(" - ").append(ex.getMessage()).append("\n");
        }
        
        logMessage.append("=== RESPONSE END [").append(requestId).append("] ===");
        logger.info(logMessage.toString());
    }
    
    private String getRequestBody(HttpServletRequest request) throws IOException {
        if (request instanceof RequestLoggingFilter.CachedBodyHttpServletRequest) {
            return ((RequestLoggingFilter.CachedBodyHttpServletRequest) request).getBody();
        } else {
            BufferedReader reader = new BufferedReader(new InputStreamReader(request.getInputStream()));
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }
}
