# Authentication System

A comprehensive authentication and authorization system built with Spring Boot and MongoDB, featuring a modern web-based management interface.

## Features

### Core Functionality
- **Organizations**: Multi-tenant organization management
- **Users**: User management with activation/deactivation
- **Roles**: Role-based access control
- **Groups**: User grouping and management
- **Permissions**: Granular permission system
- **Resource Sets**: Resource access management
- **Gateways**: API gateway management
- **Digital Contents**: Content management system

### Web Interface
- Modern, responsive web UI
- Real-time data management
- Intuitive navigation
- Search and filter capabilities
- Modal-based forms for data entry
- Toast notifications for user feedback

## Technology Stack

- **Backend**: Spring Boot 3.x
- **Database**: MongoDB
- **Frontend**: HTML5, CSS3, JavaScript (Vanilla)
- **Styling**: Custom CSS with modern design patterns
- **Icons**: Font Awesome 6

## Getting Started

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- MongoDB 4.4+

### Installation

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd auth
   ```

2. **Start MongoDB**
   ```bash
   # Make sure MongoDB is running on localhost:27017
   mongod
   ```

3. **Run the application**
   ```bash
   ./mvnw spring-boot:run
   ```

4. **Access the web interface**
   ```
   http://localhost:8080
   ```

## API Endpoints

### Organizations
- `GET /api/organisations` - Get all organizations
- `POST /api/organisations` - Create organization
- `GET /api/organisations/{id}` - Get organization by ID
- `PUT /api/organisations/{id}` - Update organization
- `DELETE /api/organisations/{id}` - Delete organization

### Users
- `GET /api/users/org/{orgId}` - Get users by organization
- `POST /api/users` - Create user
- `GET /api/users/{id}` - Get user by ID
- `PUT /api/users/{id}` - Update user
- `DELETE /api/users/{id}` - Delete user
- `PUT /api/users/{id}/activate` - Activate user
- `PUT /api/users/{id}/deactivate` - Deactivate user

### Roles
- `GET /api/roles` - Get all roles
- `POST /api/roles` - Create role
- `GET /api/roles/org/{orgId}` - Get roles by organization
- `PUT /api/roles/{id}` - Update role
- `DELETE /api/roles/{id}` - Delete role

### Groups
- `GET /api/groups/org/{orgId}` - Get groups by organization
- `POST /api/groups` - Create group
- `PUT /api/groups/{id}` - Update group
- `DELETE /api/groups/{id}` - Delete group

### Permissions
- `GET /api/permissions/org/{orgId}` - Get permissions by organization
- `POST /api/permissions` - Create permission
- `PUT /api/permissions/{id}` - Update permission
- `DELETE /api/permissions/{id}` - Delete permission

### Resource Sets
- `GET /api/resourcesets/org/{orgId}` - Get resource sets by organization
- `POST /api/resourcesets` - Create resource set
- `PUT /api/resourcesets/{id}` - Update resource set
- `DELETE /api/resourcesets/{id}` - Delete resource set

### Gateways
- `GET /api/gateways/org/{orgId}` - Get gateways by organization
- `POST /api/gateways` - Create gateway
- `PUT /api/gateways/{id}` - Update gateway
- `DELETE /api/gateways/{id}` - Delete gateway

### Digital Contents
- `GET /api/contents/org/{orgId}` - Get contents by organization
- `POST /api/contents` - Create content
- `PUT /api/contents/{id}` - Update content
- `DELETE /api/contents/{id}` - Delete content

## Web Interface Usage

### Navigation
The web interface is organized into sections accessible via the top navigation bar:
- **Organizations**: Manage multi-tenant organizations
- **Users**: User management within organizations
- **Roles**: Role-based access control
- **Groups**: User grouping
- **Permissions**: Granular permissions
- **Resources**: Resource set management
- **Gateways**: API gateway configuration
- **Contents**: Digital content management

### Common Operations

#### Creating New Items
1. Click the "New [Item Type]" button in the respective section
2. Fill out the required fields in the modal form
3. Click "Save" to create the item

#### Editing Items
1. Click the "Edit" button on any item card
2. Modify the fields in the modal form
3. Click "Save" to update the item

#### Deleting Items
1. Click the "Delete" button on any item card
2. Confirm the deletion in the popup dialog

#### Searching and Filtering
- Use the search bars to find specific items
- Select organizations from dropdowns to filter data
- Use the "Load" buttons to refresh data

### User Management Features
- **Activation/Deactivation**: Toggle user status
- **Organization-based filtering**: View users by organization
- **Search by username/email**: Find specific users quickly

## Development

### Project Structure
```
src/
├── main/
│   ├── java/com/dsh/auth/
│   │   ├── controller/     # REST API controllers
│   │   ├── entity/         # MongoDB entities
│   │   ├── repository/     # Data access layer
│   │   ├── service/        # Business logic
│   │   └── config/         # Configuration classes
│   └── resources/
│       ├── static/         # Web UI files
│       │   ├── index.html  # Main UI page
│       │   ├── styles.css  # Styling
│       │   └── script.js   # JavaScript functionality
│       └── application.properties
```

### Customization

#### Styling
- Modify `src/main/resources/static/styles.css` to customize the appearance
- The UI uses CSS custom properties for easy theming

#### Functionality
- Edit `src/main/resources/static/script.js` to modify UI behavior
- Add new API endpoints in the respective controller classes

#### Data Models
- Update entity classes in `src/main/java/com/dsh/auth/entity/`
- Modify corresponding repository and service classes

## Security Considerations

- The current implementation is for development/demo purposes
- For production use, implement proper authentication and authorization
- Add input validation and sanitization
- Implement rate limiting and security headers
- Use HTTPS in production environments

## Troubleshooting

### Common Issues

1. **MongoDB Connection Error**
   - Ensure MongoDB is running on localhost:27017
   - Check if the database `auth-db` exists

2. **Port Already in Use**
   - Change the port in `application.properties`
   - Or stop the process using port 8080

3. **CORS Issues**
   - The application includes CORS configuration for development
   - For production, configure specific allowed origins

4. **Static Files Not Loading**
   - Ensure files are in the correct `static/` directory
   - Check browser console for 404 errors

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Test thoroughly
5. Submit a pull request

## License

This project is licensed under the MIT License - see the LICENSE file for details. 