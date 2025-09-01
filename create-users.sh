#!/bin/bash

# Script to create users, organizations, and group assignments
# Base URL for the API
BASE_URL="http://localhost:8080/api"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_status() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

# Function to make API calls and handle responses
make_api_call() {
    local method=$1
    local endpoint=$2
    local data=$3
    local description=$4
    local user_id=$5
    local org_id=$6
    
    print_status "$description..."
    
    # Build curl command with proper header handling
    local curl_cmd="curl -s -w \"\n%{http_code}\" -X $method"
    
    # Add Content-Type header
    curl_cmd="$curl_cmd -H \"Content-Type: application/json\""
    
    # Add user ID header if provided
    if [ -n "$user_id" ]; then
        curl_cmd="$curl_cmd -H \"X-User-ID: $user_id\""
    fi
    
    # Add org ID header if provided
    if [ -n "$org_id" ]; then
        curl_cmd="$curl_cmd -H \"X-Org-ID: $org_id\""
    fi
    
    # Add data if provided
    if [ -n "$data" ]; then
        curl_cmd="$curl_cmd -d '$data'"
    fi
    
    # Add URL
    curl_cmd="$curl_cmd \"$BASE_URL$endpoint\""
    
    # Execute the curl command
    echo "Debug: Executing curl command: $curl_cmd"
    response=$(eval $curl_cmd)
    echo "Debug: Response: $response"
    
    # Extract HTTP status code (last line)
    http_code=$(echo "$response" | tail -n1)
    # Extract response body (all lines except last) - macOS compatible
    response_body=$(echo "$response" | sed '$d')
    
    if [ "$http_code" -ge 200 ] && [ "$http_code" -lt 300 ]; then
        print_success "$description completed successfully"
        echo "$response_body"
        return 0
    else
        print_error "$description failed with HTTP $http_code"
        echo "Response body: $response_body"
        echo "Curl command: $curl_cmd"
        return 1
    fi
}

# Function to extract ID from JSON response
extract_id() {
    echo "$1" | grep -o '"id":"[^"]*"' | cut -d'"' -f4 | head -1
}

# Function to extract organization ID by name
get_org_id() {
    local org_name=$1
    local response=$(curl -s -X GET "$BASE_URL/organisations/name/$org_name")
    extract_id "$response"
}

# Function to extract group ID by name and org ID
get_group_id() {
    local group_name=$1
    local org_id=$2
    local response=$(curl -s -X GET "$BASE_URL/groups/org/$org_id")
    echo "$response" | jq -r ".[] | select(.name == \"$group_name\") | .id" 2>/dev/null | head -1
}

# Function to extract user ID by username
get_user_id() {
    local username=$1
    local response=$(curl -s -X GET "$BASE_URL/users/username/$username")
    extract_id "$response"
}

echo "=========================================="
echo "User Creation Script for Auth System"
echo "=========================================="
echo ""

# Step 1: Create Organizations
print_status "Step 1: Creating organizations..."

# Get or create Marlink organization
print_status "Getting or creating Marlink organization..."
MARLINK_ORG_ID=$(get_org_id "marlink")
if [ -z "$MARLINK_ORG_ID" ]; then
    marlink_org_data='{
        "name": "marlink",
        "displayName": "Marlink"
    }'
    marlink_response=$(make_api_call "POST" "/organisations" "$marlink_org_data" "Creating Marlink organization")
    if [ $? -eq 0 ]; then
        MARLINK_ORG_ID=$(extract_id "$marlink_response")
        print_success "Marlink organization created with ID: $MARLINK_ORG_ID"
    else
        print_error "Failed to create Marlink organization"
        exit 1
    fi
else
    print_success "Marlink organization already exists with ID: $MARLINK_ORG_ID"
fi

# Get or create Zurich organization
print_status "Getting or creating Zurich organization..."
ZURICH_ORG_ID=$(get_org_id "zurich")
if [ -z "$ZURICH_ORG_ID" ]; then
    zurich_org_data='{
        "name": "zurich",
        "displayName": "Zurich"
    }'
    zurich_response=$(make_api_call "POST" "/organisations" "$zurich_org_data" "Creating Zurich organization")
    if [ $? -eq 0 ]; then
        ZURICH_ORG_ID=$(extract_id "$zurich_response")
        print_success "Zurich organization created with ID: $ZURICH_ORG_ID"
    else
        print_error "Failed to create Zurich organization"
        exit 1
    fi
else
    print_success "Zurich organization already exists with ID: $ZURICH_ORG_ID"
fi

echo ""

# Step 2: Create Users
print_status "Step 2: Creating users..."

# Portal Super Admin
arya_user_data='{
    "username": "arya",
    "email": "arya@portal.com",
    "firstName": "Arya",
    "lastName": "Portal Super Admin",
    "admin": false,
    "superAdmin": true
}'
arya_response=$(make_api_call "POST" "/users" "$arya_user_data" "Creating Arya (Portal Super Admin)")
if [ $? -eq 0 ]; then
    ARYA_USER_ID=$(extract_id "$arya_response")
    print_success "Arya created with ID: $ARYA_USER_ID"
else
    print_error "Failed to create Arya"
    exit 1
fi

# Portal Admin
anu_user_data='{
    "username": "anu",
    "email": "anu@portal.com",
    "firstName": "Anu",
    "lastName": "Portal Admin",
    "admin": true,
    "superAdmin": false
}'
anu_response=$(make_api_call "POST" "/users" "$anu_user_data" "Creating Anu (Portal Admin)")
if [ $? -eq 0 ]; then
    ANU_USER_ID=$(extract_id "$anu_response")
    print_success "Anu created with ID: $ANU_USER_ID"
else
    print_error "Failed to create Anu"
    exit 1
fi

# Marlink Users
mahesh_user_data='{
    "username": "mahesh",
    "email": "mahesh@marlink.com",
    "firstName": "Mahesh",
    "lastName": "Marlink Org Admin",
    "admin": false,
    "superAdmin": false
}'
mahesh_response=$(make_api_call "POST" "/users" "$mahesh_user_data" "Creating Mahesh (Marlink Org Admin)")
if [ $? -eq 0 ]; then
    MAHESH_USER_ID=$(extract_id "$mahesh_response")
    print_success "Mahesh created with ID: $MAHESH_USER_ID"
else
    print_error "Failed to create Mahesh"
    exit 1
fi

harini_user_data='{
    "username": "harini",
    "email": "harini@marlink.com",
    "firstName": "Harini",
    "lastName": "Marlink Gateway Manager",
    "admin": false,
    "superAdmin": false
}'
harini_response=$(make_api_call "POST" "/users" "$harini_user_data" "Creating Harini (Marlink Gateway Manager)")
if [ $? -eq 0 ]; then
    HARINI_USER_ID=$(extract_id "$harini_response")
    print_success "Harini created with ID: $HARINI_USER_ID"
else
    print_error "Failed to create Harini"
    exit 1
fi

rajesh_user_data='{
    "username": "rajesh",
    "email": "rajesh@marlink.com",
    "firstName": "Rajesh",
    "lastName": "Marlink Content Manager",
    "admin": false,
    "superAdmin": false
}'
rajesh_response=$(make_api_call "POST" "/users" "$rajesh_user_data" "Creating Rajesh (Marlink Content Manager)")
if [ $? -eq 0 ]; then
    RAJESH_USER_ID=$(extract_id "$rajesh_response")
    print_success "Rajesh created with ID: $RAJESH_USER_ID"
else
    print_error "Failed to create Rajesh"
    exit 1
fi

mani_user_data='{
    "username": "mani",
    "email": "mani@marlink.com",
    "firstName": "Mani",
    "lastName": "Marlink Internal User",
    "admin": false,
    "superAdmin": false
}'
mani_response=$(make_api_call "POST" "/users" "$mani_user_data" "Creating Mani (Marlink Internal User)")
if [ $? -eq 0 ]; then
    MANI_USER_ID=$(extract_id "$mani_response")
    print_success "Mani created with ID: $MANI_USER_ID"
else
    print_error "Failed to create Mani"
    exit 1
fi

ram_user_data='{
    "username": "ram",
    "email": "ram@marlink.com",
    "firstName": "Ram",
    "lastName": "Marlink External User",
    "admin": false,
    "superAdmin": false
}'
ram_response=$(make_api_call "POST" "/users" "$ram_user_data" "Creating Ram (Marlink External User)")
if [ $? -eq 0 ]; then
    RAM_USER_ID=$(extract_id "$ram_response")
    print_success "Ram created with ID: $RAM_USER_ID"
else
    print_error "Failed to create Ram"
    exit 1
fi

shiva_user_data='{
    "username": "shiva",
    "email": "shiva@marlink.com",
    "firstName": "Shiva",
    "lastName": "Marlink Selected Resources User",
    "admin": false,
    "superAdmin": false
}'
shiva_response=$(make_api_call "POST" "/users" "$shiva_user_data" "Creating Shiva (Marlink External User)")
if [ $? -eq 0 ]; then
    SHIVA_USER_ID=$(extract_id "$shiva_response")
    print_success "Shiva created with ID: $SHIVA_USER_ID"
else
    print_error "Failed to create Shiva"
    exit 1
fi

# Zurich Users
john_user_data='{
    "username": "john",
    "email": "john@zurich.com",
    "firstName": "John",
    "lastName": "Zurich Org Admin",
    "admin": false,
    "superAdmin": false
}'
john_response=$(make_api_call "POST" "/users" "$john_user_data" "Creating John (Zurich Org Admin)")
if [ $? -eq 0 ]; then
    JOHN_USER_ID=$(extract_id "$john_response")
    print_success "John created with ID: $JOHN_USER_ID"
else
    print_error "Failed to create John"
    exit 1
fi

senthil_user_data='{
    "username": "senthil",
    "email": "senthil@zurich.com",
    "firstName": "Senthil",
    "lastName": "Zurich Gateway Manager",
    "admin": false,
    "superAdmin": false
}'
senthil_response=$(make_api_call "POST" "/users" "$senthil_user_data" "Creating Senthil (Zurich Gateway Manager)")
if [ $? -eq 0 ]; then
    SENTHIL_USER_ID=$(extract_id "$senthil_response")
    print_success "Senthil created with ID: $SENTHIL_USER_ID"
else
    print_error "Failed to create Senthil"
    exit 1
fi

raj_user_data='{
    "username": "raj",
    "email": "raj@zurich.com",
    "firstName": "Raj",
    "lastName": "Zurich Content Manager",
    "admin": false,
    "superAdmin": false
}'
raj_response=$(make_api_call "POST" "/users" "$raj_user_data" "Creating Raj (Zurich Content Manager)")
if [ $? -eq 0 ]; then
    RAJ_USER_ID=$(extract_id "$raj_response")
    print_success "Raj created with ID: $RAJ_USER_ID"
else
    print_error "Failed to create Raj"
    exit 1
fi

ritu_user_data='{
    "username": "ritu",
    "email": "ritu@zurich.com",
    "firstName": "Ritu",
    "lastName": "Zurich Internal User",
    "admin": false,
    "superAdmin": false
}'
ritu_response=$(make_api_call "POST" "/users" "$ritu_user_data" "Creating Ritu (Zurich Internal User)")
if [ $? -eq 0 ]; then
    RITU_USER_ID=$(extract_id "$ritu_response")
    print_success "Ritu created with ID: $RITU_USER_ID"
else
    print_error "Failed to create Ritu"
    exit 1
fi

guru_user_data='{
    "username": "guru",
    "email": "guru@zurich.com",
    "firstName": "Guru",
    "lastName": "Zurich External User",
    "admin": false,
    "superAdmin": false
}'
guru_response=$(make_api_call "POST" "/users" "$guru_user_data" "Creating Guru (Zurich Internal User)")
if [ $? -eq 0 ]; then
    GURU_USER_ID=$(extract_id "$guru_response")
    print_success "Guru created with ID: $GURU_USER_ID"
else
    print_error "Failed to create Guru"
    exit 1
fi

divyansh_user_data='{
    "username": "divyansh",
    "email": "divyansh@zurich.com",
    "firstName": "Divyansh",
    "lastName": "Zurich Selected Resources User",
    "admin": false,
    "superAdmin": false
}'
divyansh_response=$(make_api_call "POST" "/users" "$divyansh_user_data" "Creating Divyansh (Zurich External User)")
if [ $? -eq 0 ]; then
    DIVYANSH_USER_ID=$(extract_id "$divyansh_response")
    print_success "Divyansh created with ID: $DIVYANSH_USER_ID"
else
    print_error "Failed to create Divyansh"
    exit 1
fi

echo ""

karthik_user_data='{
    "username": "karthik",
    "email": "karthik@zurich.com",
    "firstName": "Karthik",
    "lastName": "Multi Org User",
    "admin": false,
    "superAdmin": false
}'
karthik_response=$(make_api_call "POST" "/users" "$karthik_user_data" "Creating Karthik (Multi Org User)")
if [ $? -eq 0 ]; then
    KARTHIK_USER_ID=$(extract_id "$karthik_response")
    print_success "Karthik created with ID: $KARTHIK_USER_ID"
else
    print_error "Failed to create Karthik"
    exit 1
fi

echo ""

# Step 3: Associate Users with Organizations
print_status "Step 3: Associating users with organizations..."

# Marlink users
make_api_call "POST" "/v1/org-users/add?userId=$MAHESH_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Mahesh to Marlink organization"
make_api_call "POST" "/v1/org-users/add?userId=$HARINI_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Harini to Marlink organization"
make_api_call "POST" "/v1/org-users/add?userId=$RAJESH_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Rajesh to Marlink organization"
make_api_call "POST" "/v1/org-users/add?userId=$MANI_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Mani to Marlink organization"
make_api_call "POST" "/v1/org-users/add?userId=$RAM_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Ram to Marlink organization"
make_api_call "POST" "/v1/org-users/add?userId=$SHIVA_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Shiva to Marlink organization"
make_api_call "POST" "/v1/org-users/add?userId=$KARTHIK_USER_ID&orgId=$MARLINK_ORG_ID&invitedBy=system" "" "Adding Karthik to Marlink organization"

# Zurich users
make_api_call "POST" "/v1/org-users/add?userId=$JOHN_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding John to Zurich organization"
make_api_call "POST" "/v1/org-users/add?userId=$SENTHIL_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding Senthil to Zurich organization"
make_api_call "POST" "/v1/org-users/add?userId=$RAJ_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding Raj to Zurich organization"
make_api_call "POST" "/v1/org-users/add?userId=$RITU_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding Ritu to Zurich organization"
make_api_call "POST" "/v1/org-users/add?userId=$GURU_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding Guru to Zurich organization"
make_api_call "POST" "/v1/org-users/add?userId=$DIVYANSH_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding Divyansh to Zurich organization"
make_api_call "POST" "/v1/org-users/add?userId=$KARTHIK_USER_ID&orgId=$ZURICH_ORG_ID&invitedBy=system" "" "Adding Karthik to Zurich organization"

echo ""

# Step 4: Create Custom Groups for Selected Resources Users
print_status "Step 4: Creating custom groups for selected resources users..."

# Create Marlink Selected Resources Group
marlink_selected_group_data='{
    "name": "MARLINK-SELECTED-RESOURCES-GROUP",
    "orgId": "'$MARLINK_ORG_ID'",
    "defaultGroup": false,
    "roles": [],
    "resourceAccesses": []
}'
marlink_selected_response=$(make_api_call "POST" "/groups" "$marlink_selected_group_data" "Creating Marlink Selected Resources Group")
if [ $? -eq 0 ]; then
    MARLINK_SELECTED_GROUP_ID=$(extract_id "$marlink_selected_response")
    print_success "Marlink Selected Resources Group created with ID: $MARLINK_SELECTED_GROUP_ID"
else
    print_error "Failed to create Marlink Selected Resources Group"
    exit 1
fi

# Create Zurich Selected Resources Group
zurich_selected_group_data='{
    "name": "ZURICH-SELECTED-RESOURCES-GROUP",
    "orgId": "'$ZURICH_ORG_ID'",
    "defaultGroup": false,
    "roles": [],
    "resourceAccesses": []
}'
zurich_selected_response=$(make_api_call "POST" "/groups" "$zurich_selected_group_data" "Creating Zurich Selected Resources Group")
if [ $? -eq 0 ]; then
    ZURICH_SELECTED_GROUP_ID=$(extract_id "$zurich_selected_response")
    print_success "Zurich Selected Resources Group created with ID: $ZURICH_SELECTED_GROUP_ID"
else
    print_error "Failed to create Zurich Selected Resources Group"
    exit 1
fi

# Validate that all selected group IDs are present
if [ -z "$MARLINK_SELECTED_GROUP_ID" ] || [ -z "$ZURICH_SELECTED_GROUP_ID" ]; then
    print_error "Failed to extract all selected group IDs. Please check if groups were created properly."
    exit 1
fi

echo ""

# Step 5: Get Default Group IDs and Assign Users to Groups
print_status "Step 5: Getting default group IDs and assigning users to groups..."

# Wait a moment for groups to be created
sleep 2

# Get Marlink default group IDs
print_status "Getting Marlink default group IDs..."
marlink_groups_response=$(curl -s -X GET "$BASE_URL/groups/org/$MARLINK_ORG_ID")

# Extract group IDs using jq for better JSON parsing
MARLINK_ORG_ADMIN_GROUP_ID=$(echo "$marlink_groups_response" | jq -r '.[] | select(.name == "ORG-ADMIN-GROUP") | .id' 2>/dev/null | head -1)
MARLINK_GATEWAY_MANAGER_GROUP_ID=$(echo "$marlink_groups_response" | jq -r '.[] | select(.name == "GATEWAY-MANAGER-GROUP") | .id' 2>/dev/null | head -1)
MARLINK_CONTENT_MANAGER_GROUP_ID=$(echo "$marlink_groups_response" | jq -r '.[] | select(.name == "CONTENT-MANAGER-GROUP") | .id' 2>/dev/null | head -1)
MARLINK_INTERNAL_USER_GROUP_ID=$(echo "$marlink_groups_response" | jq -r '.[] | select(.name == "INTERNAL-USER-GROUP") | .id' 2>/dev/null | head -1)
MARLINK_EXTERNAL_USER_GROUP_ID=$(echo "$marlink_groups_response" | jq -r '.[] | select(.name == "EXTERNAL-USER-GROUP") | .id' 2>/dev/null | head -1)

print_success "Marlink ORG-ADMIN-GROUP ID: $MARLINK_ORG_ADMIN_GROUP_ID"
print_success "Marlink GATEWAY-MANAGER-GROUP ID: $MARLINK_GATEWAY_MANAGER_GROUP_ID"
print_success "Marlink CONTENT-MANAGER-GROUP ID: $MARLINK_CONTENT_MANAGER_GROUP_ID"
print_success "Marlink INTERNAL-USER-GROUP ID: $MARLINK_INTERNAL_USER_GROUP_ID"

# Validate that all Marlink group IDs are present
if [ -z "$MARLINK_ORG_ADMIN_GROUP_ID" ] || [ -z "$MARLINK_GATEWAY_MANAGER_GROUP_ID" ] || [ -z "$MARLINK_CONTENT_MANAGER_GROUP_ID" ] || [ -z "$MARLINK_INTERNAL_USER_GROUP_ID" ]; then
    print_error "Failed to extract all Marlink group IDs. Please check if groups were created properly."
    exit 1
fi

# Get Zurich default group IDs
print_status "Getting Zurich default group IDs..."
zurich_groups_response=$(curl -s -X GET "$BASE_URL/groups/org/$ZURICH_ORG_ID")

# Extract group IDs using jq for better JSON parsing
ZURICH_ORG_ADMIN_GROUP_ID=$(echo "$zurich_groups_response" | jq -r '.[] | select(.name == "ORG-ADMIN-GROUP") | .id' 2>/dev/null | head -1)
ZURICH_GATEWAY_MANAGER_GROUP_ID=$(echo "$zurich_groups_response" | jq -r '.[] | select(.name == "GATEWAY-MANAGER-GROUP") | .id' 2>/dev/null | head -1)
ZURICH_CONTENT_MANAGER_GROUP_ID=$(echo "$zurich_groups_response" | jq -r '.[] | select(.name == "CONTENT-MANAGER-GROUP") | .id' 2>/dev/null | head -1)
ZURICH_INTERNAL_USER_GROUP_ID=$(echo "$zurich_groups_response" | jq -r '.[] | select(.name == "INTERNAL-USER-GROUP") | .id' 2>/dev/null | head -1)
ZURICH_EXTERNAL_USER_GROUP_ID=$(echo "$zurich_groups_response" | jq -r '.[] | select(.name == "EXTERNAL-USER-GROUP") | .id' 2>/dev/null | head -1)

print_success "Zurich ORG-ADMIN-GROUP ID: $ZURICH_ORG_ADMIN_GROUP_ID"
print_success "Zurich GATEWAY-MANAGER-GROUP ID: $ZURICH_GATEWAY_MANAGER_GROUP_ID"
print_success "Zurich CONTENT-MANAGER-GROUP ID: $ZURICH_CONTENT_MANAGER_GROUP_ID"
print_success "Zurich INTERNAL-USER-GROUP ID: $ZURICH_INTERNAL_USER_GROUP_ID"

# Validate that all Zurich group IDs are present
if [ -z "$ZURICH_ORG_ADMIN_GROUP_ID" ] || [ -z "$ZURICH_GATEWAY_MANAGER_GROUP_ID" ] || [ -z "$ZURICH_CONTENT_MANAGER_GROUP_ID" ] || [ -z "$ZURICH_INTERNAL_USER_GROUP_ID" ]; then
    print_error "Failed to extract all Zurich group IDs. Please check if groups were created properly."
    exit 1
fi

echo ""

# Marlink group assignments
print_status "Assigning Marlink users to groups..."
make_api_call "POST" "/user-groups/assign?userId=$MAHESH_USER_ID&groupId=$MARLINK_ORG_ADMIN_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Mahesh to ORG-ADMIN-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$HARINI_USER_ID&groupId=$MARLINK_GATEWAY_MANAGER_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Harini to GATEWAY-MANAGER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$RAJESH_USER_ID&groupId=$MARLINK_CONTENT_MANAGER_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Rajesh to CONTENT-MANAGER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$MANI_USER_ID&groupId=$MARLINK_INTERNAL_USER_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Mani to INTERNAL-USER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$RAM_USER_ID&groupId=$MARLINK_EXTERNAL_USER_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Ram to EXTERNAL-USER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$SHIVA_USER_ID&groupId=$MARLINK_SELECTED_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Shiva to MARLINK-SELECTED-RESOURCES-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$KARTHIK_USER_ID&groupId=$MARLINK_ORG_ADMIN_GROUP_ID&orgId=$MARLINK_ORG_ID&assignedBy=system" "" "Adding Karthik to MARLINK_ORG_ADMIN_GROUP_ID"

# Zurich group assignments
print_status "Assigning Zurich users to groups..."
make_api_call "POST" "/user-groups/assign?userId=$JOHN_USER_ID&groupId=$ZURICH_ORG_ADMIN_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding John to ORG-ADMIN-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$SENTHIL_USER_ID&groupId=$ZURICH_GATEWAY_MANAGER_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding Senthil to GATEWAY-MANAGER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$RAJ_USER_ID&groupId=$ZURICH_CONTENT_MANAGER_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding Raj to CONTENT-MANAGER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$RITU_USER_ID&groupId=$ZURICH_INTERNAL_USER_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding Ritu to INTERNAL-USER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$GURU_USER_ID&groupId=$ZURICH_EXTERNAL_USER_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding Guru to EXTERNAL-USER-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$DIVYANSH_USER_ID&groupId=$ZURICH_SELECTED_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding Divyansh to ZURICH-SELECTED-RESOURCES-GROUP"
make_api_call "POST" "/user-groups/assign?userId=$KARTHIK_USER_ID&groupId=$ZURICH_INTERNAL_USER_GROUP_ID&orgId=$ZURICH_ORG_ID&assignedBy=system" "" "Adding Karthik to ORG-ADMIN-GROUP"


echo ""

# Step 6: Create Gateways for Testing
print_status "Step 6: Creating gateways for testing..."

# Create Marlink Gateways
print_status "Creating Marlink gateways..."

# Gateway 1 - Marlink
marlink_gateway1_data='{
    "name": "Marlink-API-Gateway-1",
    "description": "Primary API Gateway for Marlink services",
    "url": "https://api.marlink.com/v1"
}'
marlink_gateway1_response=$(make_api_call "POST" "/gateways" "$marlink_gateway1_data" "Creating Marlink Gateway 1" "$MAHESH_USER_ID" "$MARLINK_ORG_ID")
if [ $? -eq 0 ]; then
    MARLINK_GATEWAY1_ID=$(extract_id "$marlink_gateway1_response")
    print_success "Marlink Gateway 1 created with ID: $MARLINK_GATEWAY1_ID"
else
    print_error "Failed to create Marlink Gateway 1"
    exit 1
fi

# Gateway 2 - Marlink
marlink_gateway2_data='{
    "name": "Marlink-API-Gateway-2",
    "description": "Secondary API Gateway for Marlink backup services",
    "url": "https://api-backup.marlink.com/v1"
}'
marlink_gateway2_response=$(make_api_call "POST" "/gateways" "$marlink_gateway2_data" "Creating Marlink Gateway 2" "$MAHESH_USER_ID" "$MARLINK_ORG_ID")
if [ $? -eq 0 ]; then
    MARLINK_GATEWAY2_ID=$(extract_id "$marlink_gateway2_response")
    print_success "Marlink Gateway 2 created with ID: $MARLINK_GATEWAY2_ID"
else
    print_error "Failed to create Marlink Gateway 2"
    exit 1
fi

# Gateway 3 - Marlink
marlink_gateway3_data='{
    "name": "Marlink-API-Gateway-3",
    "description": "Internal API Gateway for Marlink development services",
    "url": "https://api-dev.marlink.com/v1"
}'
marlink_gateway3_response=$(make_api_call "POST" "/gateways" "$marlink_gateway3_data" "Creating Marlink Gateway 3" "$MAHESH_USER_ID" "$MARLINK_ORG_ID")
if [ $? -eq 0 ]; then
    MARLINK_GATEWAY3_ID=$(extract_id "$marlink_gateway3_response")
    print_success "Marlink Gateway 3 created with ID: $MARLINK_GATEWAY3_ID"
else
    print_error "Failed to create Marlink Gateway 3"
    exit 1
fi

# Create Zurich Gateways
print_status "Creating Zurich gateways..."

# Gateway 1 - Zurich
zurich_gateway1_data='{
    "name": "Zurich-API-Gateway-1",
    "description": "Primary API Gateway for Zurich services",
    "url": "https://api.zurich.com/v1"
}'
zurich_gateway1_response=$(make_api_call "POST" "/gateways" "$zurich_gateway1_data" "Creating Zurich Gateway 1" "$JOHN_USER_ID" "$ZURICH_ORG_ID")
if [ $? -eq 0 ]; then
    ZURICH_GATEWAY1_ID=$(extract_id "$zurich_gateway1_response")
    print_success "Zurich Gateway 1 created with ID: $ZURICH_GATEWAY1_ID"
else
    print_error "Failed to create Zurich Gateway 1"
    exit 1
fi

# Gateway 2 - Zurich
zurich_gateway2_data='{
    "name": "Zurich-API-Gateway-2",
    "description": "Secondary API Gateway for Zurich backup services",
    "url": "https://api-backup.zurich.com/v1"
}'
zurich_gateway2_response=$(make_api_call "POST" "/gateways" "$zurich_gateway2_data" "Creating Zurich Gateway 2" "$JOHN_USER_ID" "$ZURICH_ORG_ID")
if [ $? -eq 0 ]; then
    ZURICH_GATEWAY2_ID=$(extract_id "$zurich_gateway2_response")
    print_success "Zurich Gateway 2 created with ID: $ZURICH_GATEWAY2_ID"
else
    print_error "Failed to create Zurich Gateway 2"
    exit 1
fi

# Gateway 3 - Zurich
zurich_gateway3_data='{
    "name": "Zurich-API-Gateway-3",
    "description": "Internal API Gateway for Zurich development services",
    "url": "https://api-dev.zurich.com/v1"
}'
zurich_gateway3_response=$(make_api_call "POST" "/gateways" "$zurich_gateway3_data" "Creating Zurich Gateway 3" "$JOHN_USER_ID" "$ZURICH_ORG_ID")
if [ $? -eq 0 ]; then
    ZURICH_GATEWAY3_ID=$(extract_id "$zurich_gateway3_response")
    print_success "Zurich Gateway 3 created with ID: $ZURICH_GATEWAY3_ID"
else
    print_error "Failed to create Zurich Gateway 3"
    exit 1
fi

echo ""

# Step 7: Create Digital Contents (APIs) for Testing
print_status "Step 7: Creating digital contents (APIs) for testing..."

# Create Marlink Digital Contents
print_status "Creating Marlink digital contents..."

# API 1 - Marlink
marlink_api1_data='{
    "name": "Marlink-User-Management-API",
    "visibility": "INTERNAL",
    "description": "User management and authentication API for Marlink",
    "versions": [
        {
            "version": "1.0.0",
            "description": "Initial release with basic user management",
            "changeLog": "Initial version with user CRUD operations"
        },
        {
            "version": "1.1.0",
            "description": "Added role-based access control",
            "changeLog": "Enhanced with RBAC and permission management"
        }
    ]
}'
marlink_api1_response=$(make_api_call "POST" "/contents" "$marlink_api1_data" "Creating Marlink API 1" "$RAJESH_USER_ID" "$MARLINK_ORG_ID")
if [ $? -eq 0 ]; then
    MARLINK_API1_ID=$(extract_id "$marlink_api1_response")
    print_success "Marlink API 1 created with ID: $MARLINK_API1_ID"
else
    print_error "Failed to create Marlink API 1"
    exit 1
fi

# API 2 - Marlink
marlink_api2_data='{
    "name": "Marlink-Payment-API",
    "visibility": "INTERNAL",
    "description": "Payment processing and billing API for Marlink",
    "versions": [
        {
            "version": "2.0.0",
            "description": "Payment processing with multiple payment methods",
            "changeLog": "Support for credit cards, bank transfers, and digital wallets"
        }
    ]
}'
marlink_api2_response=$(make_api_call "POST" "/contents" "$marlink_api2_data" "Creating Marlink API 2" "$RAJESH_USER_ID" "$MARLINK_ORG_ID")
if [ $? -eq 0 ]; then
    MARLINK_API2_ID=$(extract_id "$marlink_api2_response")
    print_success "Marlink API 2 created with ID: $MARLINK_API2_ID"
else
    print_error "Failed to create Marlink API 2"
    exit 1
fi

# API 3 - Marlink
marlink_api3_data='{
    "name": "Marlink-Analytics-API",
    "visibility": "INTERNAL",
    "description": "Data analytics and reporting API for Marlink",
    "versions": [
        {
            "version": "1.5.0",
            "description": "Real-time analytics and reporting",
            "changeLog": "Added real-time dashboards and custom report generation"
        }
    ]
}'
marlink_api3_response=$(make_api_call "POST" "/contents" "$marlink_api3_data" "Creating Marlink API 3" "$RAJESH_USER_ID" "$MARLINK_ORG_ID")
if [ $? -eq 0 ]; then
    MARLINK_API3_ID=$(extract_id "$marlink_api3_response")
    print_success "Marlink API 3 created with ID: $MARLINK_API3_ID"
else
    print_error "Failed to create Marlink API 3"
    exit 1
fi

# Create Zurich Digital Contents
print_status "Creating Zurich digital contents..."

# API 1 - Zurich
zurich_api1_data='{
    "name": "Zurich-Insurance-API",
    "visibility": "INTERNAL",
    "description": "Insurance policy management API for Zurich",
    "versions": [
        {
            "version": "3.0.0",
            "description": "Comprehensive insurance policy management",
            "changeLog": "Full policy lifecycle management with claims processing"
        }
    ]
}'
zurich_api1_response=$(make_api_call "POST" "/contents" "$zurich_api1_data" "Creating Zurich API 1" "$RAJ_USER_ID" "$ZURICH_ORG_ID")
if [ $? -eq 0 ]; then
    ZURICH_API1_ID=$(extract_id "$zurich_api1_response")
    print_success "Zurich API 1 created with ID: $ZURICH_API1_ID"
else
    print_error "Failed to create Zurich API 1"
    exit 1
fi

# API 2 - Zurich
zurich_api2_data='{
    "name": "Zurich-Claims-API",
    "visibility": "INTERNAL",
    "description": "Claims processing and management API for Zurich",
    "versions": [
        {
            "version": "2.1.0",
            "description": "Automated claims processing with AI",
            "changeLog": "AI-powered claims assessment and automated processing"
        }
    ]
}'
zurich_api2_response=$(make_api_call "POST" "/contents" "$zurich_api2_data" "Creating Zurich API 2" "$RAJ_USER_ID" "$ZURICH_ORG_ID")
if [ $? -eq 0 ]; then
    ZURICH_API2_ID=$(extract_id "$zurich_api2_response")
    print_success "Zurich API 2 created with ID: $ZURICH_API2_ID"
else
    print_error "Failed to create Zurich API 2"
    exit 1
fi

# API 3 - Zurich
zurich_api3_data='{
    "name": "Zurich-Risk-Assessment-API",
    "visibility": "INTERNAL",
    "description": "Risk assessment and underwriting API for Zurich",
    "versions": [
        {
            "version": "1.8.0",
            "description": "Advanced risk assessment algorithms",
            "changeLog": "Machine learning-based risk assessment and pricing"
        }
    ]
}'
zurich_api3_response=$(make_api_call "POST" "/contents" "$zurich_api3_data" "Creating Zurich API 3" "$RAJ_USER_ID" "$ZURICH_ORG_ID")
if [ $? -eq 0 ]; then
    ZURICH_API3_ID=$(extract_id "$zurich_api3_response")
    print_success "Zurich API 3 created with ID: $ZURICH_API3_ID"
else
    print_error "Failed to create Zurich API 3"
    exit 1
fi

echo ""
echo "=========================================="
print_success "User creation script completed successfully!"
echo "=========================================="
echo ""
echo "Summary:"
echo "- 2 Organizations created (Marlink, Zurich)"
echo "- 12 Users created with appropriate roles"
echo "- 2 Custom groups created for selected resources users"
echo "- 6 Gateways created (3 per organization)"
echo "- 6 Digital Contents/APIs created (3 per organization)"
echo "- All users associated with their respective organizations"
echo "- All users assigned to appropriate groups based on their roles"
echo ""
echo "Portal Users:"
echo "- Arya (Portal Super Admin) - superAdmin: true"
echo "- Anu (Portal Admin) - admin: true"
echo ""
echo "Marlink Users:"
echo "- Mahesh (Org Admin) - ORG-ADMIN-GROUP"
echo "- Harini (Gateway Manager) - GATEWAY-MANAGER-GROUP"
echo "- Rajesh (Content Manager) - CONTENT-MANAGER-GROUP"
echo "- Mani (Internal User) - INTERNAL-USER-GROUP"
echo "- Shiva (Selected Resources User) - MARLINK-SELECTED-RESOURCES-GROUP"
echo ""
echo "Zurich Users:"
echo "- John (Org Admin) - ORG-ADMIN-GROUP"
echo "- Senthil (Gateway Manager) - GATEWAY-MANAGER-GROUP"
echo "- Raj (Content Manager) - CONTENT-MANAGER-GROUP"
echo "- Ritu (Internal User) - INTERNAL-USER-GROUP"
echo "- Divyansh (Selected Resources User) - ZURICH-SELECTED-RESOURCES-GROUP"
echo ""
echo "Marlink Gateways:"
echo "- Marlink-API-Gateway-1 (Primary) - ID: $MARLINK_GATEWAY1_ID"
echo "- Marlink-API-Gateway-2 (Backup) - ID: $MARLINK_GATEWAY2_ID"
echo "- Marlink-API-Gateway-3 (Development) - ID: $MARLINK_GATEWAY3_ID"
echo ""
echo "Zurich Gateways:"
echo "- Zurich-API-Gateway-1 (Primary) - ID: $ZURICH_GATEWAY1_ID"
echo "- Zurich-API-Gateway-2 (Backup) - ID: $ZURICH_GATEWAY2_ID"
echo "- Zurich-API-Gateway-3 (Development) - ID: $ZURICH_GATEWAY3_ID"
echo ""
echo "Marlink APIs:"
echo "- Marlink-User-Management-API - ID: $MARLINK_API1_ID"
echo "- Marlink-Payment-API - ID: $MARLINK_API2_ID"
echo "- Marlink-Analytics-API - ID: $MARLINK_API3_ID"
echo ""
echo "Zurich APIs:"
echo "- Zurich-Insurance-API - ID: $ZURICH_API1_ID"
echo "- Zurich-Claims-API - ID: $ZURICH_API2_ID"
echo "- Zurich-Risk-Assessment-API - ID: $ZURICH_API3_ID"
