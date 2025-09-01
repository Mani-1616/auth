# API Request/Response Logging System

This document describes the comprehensive logging system implemented for all API endpoints in the authentication service.

## Overview

The logging system provides detailed logging of all HTTP requests and responses, including:
- Request details (method, URI, headers, body)
- Response details (status, headers, body, timing)
- Error handling and exceptions
- Configurable logging levels and options

## Components

### 1. LoggingInterceptor
- **Location**: `src/main/java/com/dsh/auth/config/LoggingInterceptor.java`
- **Purpose**: Main interceptor that logs request and response details
- **Features**:
  - Unique request ID generation
  - Request timing measurement
  - Header logging with sensitive data masking
  - Request/response body logging
  - Exception logging

### 2. RequestLoggingFilter
- **Location**: `src/main/java/com/dsh/auth/config/RequestLoggingFilter.java`
- **Purpose**: Caches request body for multiple reads
- **Features**:
  - Wraps HTTP requests to cache body content
  - Enables body logging without consuming the stream

### 3. ResponseLoggingFilter
- **Location**: `src/main/java/com/dsh/auth/config/ResponseLoggingFilter.java` *(Currently disabled)*
- **Purpose**: Captures response body for logging
- **Features**:
  - Wraps HTTP responses to capture body content
  - Stores response body in request attributes for logging
- **Note**: Currently disabled to prevent interference with response streams

### 4. LoggingProperties
- **Location**: `src/main/java/com/dsh/auth/config/LoggingProperties.java`
- **Purpose**: Configuration properties for logging behavior
- **Features**:
  - Enable/disable logging
  - Configure what to log (headers, body, etc.)
  - Set response body truncation limits
  - Control sensitive data masking

## Configuration

### Application Properties

Add the following to `application.properties`:

```properties
# API Request/Response Logging Configuration
app.logging.enabled=true
app.logging.log-request-headers=true
app.logging.log-request-body=true
app.logging.log-response-headers=true
app.logging.log-response-body=true
app.logging.max-response-body-length=1000
app.logging.mask-sensitive-headers=true
```

### Configuration Options

| Property | Type | Default | Description |
|----------|------|---------|-------------|
| `app.logging.enabled` | boolean | true | Enable/disable all logging |
| `app.logging.log-request-headers` | boolean | true | Log request headers |
| `app.logging.log-request-body` | boolean | true | Log request body for POST/PUT/PATCH |
| `app.logging.log-response-headers` | boolean | true | Log response headers |
| `app.logging.log-response-body` | boolean | false | Log response body *(Currently disabled)* |
| `app.logging.max-response-body-length` | int | 1000 | Maximum response body length before truncation *(Currently disabled)* |
| `app.logging.mask-sensitive-headers` | boolean | true | Mask sensitive headers (authorization, password, token) |

## Log Output Format

### Request Log Example
```
=== REQUEST START [550e8400-e29b-41d4-a716-446655440000] ===
Method: POST
URI: /api/users
Query String: N/A
Remote Address: 0:0:0:0:0:0:0:1
User Agent: Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36
Headers:
  content-type: application/json
  x-user-id: user123
  authorization: ***MASKED***
Request Body:
{"username":"john.doe","email":"john@example.com","firstName":"John","lastName":"Doe"}
=== REQUEST END [550e8400-e29b-41d4-a716-446655440000] ===
```

### Response Log Example
```
=== RESPONSE START [550e8400-e29b-41d4-a716-446655440000] ===
Status: 201
Duration: 45ms
Response Headers:
  content-type: application/json
  content-length: 156
=== RESPONSE END [550e8400-e29b-41d4-a716-446655440000] ===
```

### Error Log Example
```
=== RESPONSE START [550e8400-e29b-41d4-a716-446655440000] ===
Status: 500
Duration: 12ms
Response Headers:
  content-type: application/json
Exception: RuntimeException - User with username 'john.doe' already exists
=== RESPONSE END [550e8400-e29b-41d4-a716-446655440000] ===
```

## Testing the Logging System

A test controller is provided at `/api/test-logging` with various endpoints to test the logging functionality:

### Test Endpoints

1. **Simple GET Request**
   ```bash
   GET /api/test-logging/simple
   ```

2. **POST with Request Body**
   ```bash
   POST /api/test-logging/with-body
   Content-Type: application/json
   
   {"test": "data", "number": 123}
   ```

3. **PUT with Path Parameters and Request Body**
   ```bash
   PUT /api/test-logging/update/123?name=test
   Content-Type: application/json
   
   {"update": "data"}
   ```

4. **DELETE Request**
   ```bash
   DELETE /api/test-logging/delete/123
   ```

5. **Error Simulation**
   ```bash
   GET /api/test-logging/error
   ```

6. **Large Response Test**
   ```bash
   GET /api/test-logging/large-response
   ```

## Security Considerations

### Sensitive Data Protection
- Authorization headers are automatically masked
- Password and token headers are masked
- Request/response bodies are logged as-is (consider additional masking if needed)

### Performance Impact
- Logging adds minimal overhead
- Response body truncation prevents log flooding
- Logging can be disabled entirely if needed

### Privacy Compliance
- Ensure logging complies with data protection regulations
- Consider implementing additional data masking for sensitive fields
- Review logs regularly and implement log rotation

## Troubleshooting

### Common Issues

1. **Logs not appearing**
   - Check `app.logging.enabled=true` in application.properties
   - Verify logging level is set to INFO or DEBUG
   - Ensure the interceptor is registered in WebConfig

2. **Request body not logged**
   - Verify `app.logging.log-request-body=true`
   - Check that the request has a body (POST/PUT/PATCH)
   - Ensure RequestLoggingFilter is properly configured

3. **Response body not logged**
   - Response body logging is currently disabled to prevent interference with response streams
   - This is a known limitation of the current implementation

4. **Performance issues**
   - Reduce `app.logging.max-response-body-length`
   - Disable body logging if not needed
   - Consider disabling logging in production

### Debug Mode

To enable debug logging for the logging system itself:

```properties
logging.level.com.dsh.auth.config.LoggingInterceptor=DEBUG
logging.level.com.dsh.auth.config.RequestLoggingFilter=DEBUG
logging.level.com.dsh.auth.config.ResponseLoggingFilter=DEBUG
```

## Integration with Existing Code

The logging system is designed to be non-intrusive and requires no changes to existing controllers or services. It automatically:

- Intercepts all API requests
- Logs request and response details
- Handles exceptions gracefully
- Maintains existing functionality

## Future Enhancements

Potential improvements for the logging system:

1. **Structured Logging**: Output logs in JSON format for better parsing
2. **Log Aggregation**: Integration with ELK stack or similar
3. **Custom Masking**: Configurable field masking for sensitive data
4. **Performance Metrics**: Additional timing and performance data
5. **Audit Trail**: User action tracking and audit logs
6. **Log Rotation**: Automatic log file management
7. **Conditional Logging**: Log only specific endpoints or conditions
