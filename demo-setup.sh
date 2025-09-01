#!/bin/bash

echo "Setting up demo data for the Auth System..."

# Create a sample organization
echo "Creating sample organization..."
ORG_RESPONSE=$(curl -s -X POST http://localhost:8080/api/organisations \
  -H "Content-Type: application/json" \
  -d '{
    "name": "demo-org",
    "displayName": "Demo Organization"
  }')

ORG_ID=$(echo $ORG_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created organization with ID: $ORG_ID"

# Create a sample user
echo "Creating sample user..."
USER_RESPONSE=$(curl -s -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "username": "demo.user",
    "email": "demo@example.com",
    "firstName": "Demo",
    "lastName": "User"
  }')

USER_ID=$(echo $USER_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created user with ID: $USER_ID"

# Create a sample role
echo "Creating sample role..."
ROLE_RESPONSE=$(curl -s -X POST http://localhost:8080/api/roles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "admin",
    "description": "Administrator role",
    "orgId": "'$ORG_ID'"
  }')

ROLE_ID=$(echo $ROLE_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created role with ID: $ROLE_ID"

# Create a sample group
echo "Creating sample group..."
GROUP_RESPONSE=$(curl -s -X POST http://localhost:8080/api/groups \
  -H "Content-Type: application/json" \
  -d '{
    "name": "developers",
    "description": "Development team",
    "orgId": "'$ORG_ID'"
  }')

GROUP_ID=$(echo $GROUP_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created group with ID: $GROUP_ID"

# Create a sample permission
echo "Creating sample permission..."
PERM_RESPONSE=$(curl -s -X POST http://localhost:8080/api/permissions \
  -H "Content-Type: application/json" \
  -d '{
    "name": "read:users",
    "description": "Permission to read users",
    "orgId": "'$ORG_ID'"
  }')

PERM_ID=$(echo $PERM_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created permission with ID: $PERM_ID"

# Create a sample resource set
echo "Creating sample resource set..."
RESOURCE_RESPONSE=$(curl -s -X POST http://localhost:8080/api/resourcesets \
  -H "Content-Type: application/json" \
  -d '{
    "name": "user-resources",
    "description": "User management resources",
    "orgId": "'$ORG_ID'"
  }')

RESOURCE_ID=$(echo $RESOURCE_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created resource set with ID: $RESOURCE_ID"

# Create a sample gateway
echo "Creating sample gateway..."
GATEWAY_RESPONSE=$(curl -s -X POST http://localhost:8080/api/gateways \
  -H "Content-Type: application/json" \
  -d '{
    "name": "api-gateway",
    "url": "https://api.example.com",
    "orgId": "'$ORG_ID'"
  }')

GATEWAY_ID=$(echo $GATEWAY_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created gateway with ID: $GATEWAY_ID"

# Create a sample content
echo "Creating sample content..."
CONTENT_RESPONSE=$(curl -s -X POST http://localhost:8080/api/contents \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Welcome Guide",
    "description": "Welcome guide for new users",
    "orgId": "'$ORG_ID'"
  }')

CONTENT_ID=$(echo $CONTENT_RESPONSE | grep -o '"_id":"[^"]*"' | cut -d'"' -f4)
echo "Created content with ID: $CONTENT_ID"

# Add user to organization
echo "Adding user to organization..."
curl -s -X POST "http://localhost:8080/api/v1/org-users/add?userId=$USER_ID&orgId=$ORG_ID&invitedBy=admin" \
  -H "Content-Type: application/json"

echo "Added user to organization"

echo ""
echo "Demo setup complete!"
echo "You can now access the web interface at: http://localhost:8080"
echo ""
echo "Sample data created:"
echo "- Organization: Demo Organization (ID: $ORG_ID)"
echo "- User: demo.user (ID: $USER_ID)"
echo "- Role: admin (ID: $ROLE_ID)"
echo "- Group: developers (ID: $GROUP_ID)"
echo "- Permission: read:users (ID: $PERM_ID)"
echo "- Resource Set: user-resources (ID: $RESOURCE_ID)"
echo "- Gateway: api-gateway (ID: $GATEWAY_ID)"
echo "- Content: Welcome Guide (ID: $CONTENT_ID)" 