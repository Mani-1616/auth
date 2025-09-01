# User Setup Scripts

This directory contains scripts to create users, organizations, and group assignments for the authentication system.

## Prerequisites

1. Make sure the Spring Boot application is running on port 8080
2. Make sure MongoDB is running and accessible
3. Ensure you have `curl` installed on your system

## Scripts

### 1. `test-api.sh` - Test API Endpoints
This script tests if all required API endpoints are working correctly.

```bash
./test-api.sh
```

### 2. `create-users.sh` - Create Users and Assignments
This script creates:
- 2 Organizations (Marlink, Zurich)
- 12 Users with appropriate roles
- Organization memberships
- Group assignments

```bash
./create-users.sh
```

## Users Created

### Portal Users
- **Arya** (Portal Super Admin) - `superAdmin: true`
- **Anu** (Portal Admin) - `admin: true`

### Marlink Users
- **Mahesh** (Org Admin) - `ORG-ADMIN-GROUP`
- **Harini** (Gateway Manager) - `GATEWAY-MANAGER-GROUP`
- **Rajesh** (Content Manager) - `CONTENT-MANAGER-GROUP`
- **Mani** (Internal User) - `INTERNAL-USER-GROUP`
- **Shiva** (Selected Resources User) - `MARLINK-SELECTED-RESOURCES-GROUP`

### Zurich Users
- **John** (Org Admin) - `ORG-ADMIN-GROUP`
- **Senthil** (Gateway Manager) - `GATEWAY-MANAGER-GROUP`
- **Raj** (Content Manager) - `CONTENT-MANAGER-GROUP`
- **Ritu** (Internal User) - `INTERNAL-USER-GROUP`
- **Divyansh** (Selected Resources User) - `ZURICH-SELECTED-RESOURCES-GROUP`

## Usage

1. First, test the API endpoints:
   ```bash
   ./test-api.sh
   ```

2. If all tests pass, run the user creation script:
   ```bash
   ./create-users.sh
   ```

3. The script will provide colored output showing the progress and any errors.

## Troubleshooting

- If you get "Server is not accessible" errors, make sure the Spring Boot application is running
- If you get 404 errors, check that the application is properly started and all controllers are loaded
- If you get MongoDB connection errors, ensure MongoDB is running and accessible

## API Endpoints Used

- `POST /api/organisations` - Create organizations
- `POST /api/users` - Create users
- `POST /api/v1/org-users/add` - Add users to organizations
- `POST /api/user-groups/assign` - Assign users to groups
- `GET /api/groups/org/{orgId}` - Get groups by organization
