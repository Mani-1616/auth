#!/bin/bash

# Cleanup script to remove existing organizations and users
BASE_URL="http://localhost:8080/api"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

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

echo "=========================================="
echo "Cleanup Script for Auth System"
echo "=========================================="
echo ""

print_warning "This script will delete all organizations and users!"
print_warning "Are you sure you want to continue? (y/N)"
read -r response

if [[ ! "$response" =~ ^[Yy]$ ]]; then
    print_status "Cleanup cancelled."
    exit 0
fi

# Get all organizations
print_status "Getting all organizations..."
orgs_response=$(curl -s -X GET "$BASE_URL/organisations")
org_ids=$(echo "$orgs_response" | grep -o '"id":"[^"]*"' | cut -d'"' -f4)

if [ -n "$org_ids" ]; then
    print_status "Found organizations: $org_ids"
    
    # Delete each organization
    for org_id in $org_ids; do
        print_status "Deleting organization: $org_id"
        curl -s -X DELETE "$BASE_URL/organisations/$org_id"
        print_success "Deleted organization: $org_id"
    done
else
    print_status "No organizations found."
fi

# Get all users
print_status "Getting all users..."
users_response=$(curl -s -X GET "$BASE_URL/users")
user_ids=$(echo "$users_response" | grep -o '"id":"[^"]*"' | cut -d'"' -f4)

if [ -n "$user_ids" ]; then
    print_status "Found users: $user_ids"
    
    # Delete each user
    for user_id in $user_ids; do
        print_status "Deleting user: $user_id"
        curl -s -X DELETE "$BASE_URL/users/$user_id"
        print_success "Deleted user: $user_id"
    done
else
    print_status "No users found."
fi

echo ""
print_success "Cleanup completed successfully!"
echo "You can now run the create-users.sh script with fresh data."
