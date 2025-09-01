#!/bin/bash

BASE_URL="http://localhost:8080/api"

# Test organization creation
echo "Testing organization creation..."

curl_cmd="curl -s -w \"\n%{http_code}\" -X POST -H \"Content-Type: application/json\" -d '{\"name\": \"test-org\", \"displayName\": \"Test Organization\"}' \"$BASE_URL/organisations\""

echo "Curl command: $curl_cmd"
response=$(eval $curl_cmd)
echo "Response: $response"

# Extract HTTP status code (last line)
http_code=$(echo "$response" | tail -n1)
# Extract response body (all lines except last)
response_body=$(echo "$response" | sed '$d')

echo "HTTP Code: $http_code"
echo "Response Body: $response_body"
