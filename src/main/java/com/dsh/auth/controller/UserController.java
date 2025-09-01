package com.dsh.auth.controller;

import com.dsh.auth.entity.UserEntity;
import com.dsh.auth.entity.OrganisationEntity;
import com.dsh.auth.service.OrgUserService;
import com.dsh.auth.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private OrgUserService orgUserService;

    /**
     * Get all users
     */
    @GetMapping
    public ResponseEntity<List<UserEntity>> getAllUsers() {
        try {
            List<UserEntity> users = userService.getAllUsers();

            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve users");
        }
    }

    /**
     * Create a new user
     */
    @PostMapping
    public ResponseEntity<UserEntity> createUser(@RequestBody UserEntity user) {
        try {
            UserEntity createdUser = userService.createUser(user);
            return new ResponseEntity<>(createdUser, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create user");
        }
    }

    /**
     * Get all users for an organization
     */
    @GetMapping("/org/{orgId}")
    public ResponseEntity<List<UserEntity>> getUsersByOrgId(@PathVariable String orgId) {
        try {
            List<UserEntity> users = orgUserService.getOrganizationUsers(orgId);
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve users");
        }
    }

    /**
     * Get active users for an organization
     */
    @GetMapping("/org/{orgId}/active")
    public ResponseEntity<List<UserEntity>> getActiveUsersByOrgId(@PathVariable String orgId) {
        try {
            List<UserEntity> users = new ArrayList<>(orgUserService.getOrganizationUsers(orgId));
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve active users");
        }
    }

    /**
     * Get user by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserEntity> getUserById(@PathVariable String id) {
        try {
            Optional<UserEntity> user = userService.getUserById(id);
            return user.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user");
        }
    }

    /**
     * Get user by username
     */
    @GetMapping("/username/{username}")
    public ResponseEntity<UserEntity> getUserByUsername(@PathVariable String username) {
        try {
            Optional<UserEntity> user = userService.getUserByUsername(username);
            return user.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user");
        }
    }

    /**
     * Get user by email
     */
    @GetMapping("/email/{email}")
    public ResponseEntity<UserEntity> getUserByEmail(@PathVariable String email) {
        try {
            Optional<UserEntity> user = userService.getUserByEmail(email);
            return user.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user");
        }
    }

    /**
     * Update user
     */
    @PutMapping("/{id}")
    public ResponseEntity<UserEntity> updateUser(@PathVariable String id, @RequestBody UserEntity userDetails) {
        try {
            UserEntity updatedUser = userService.updateUser(id, userDetails);
            return new ResponseEntity<>(updatedUser, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                throw new RuntimeException("User not found");
            }
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to update user");
        }
    }

    /**
     * Delete user
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable String id) {
        try {
            userService.deleteUser(id);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                throw new RuntimeException("User not found");
            }
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete user");
        }
    }

    /**
     * Deactivate user
     */
    @PutMapping("/{id}/deactivate")
    public ResponseEntity<UserEntity> deactivateUser(@PathVariable String id) {
        try {
            UserEntity deactivatedUser = userService.deactivateUser(id);
            return new ResponseEntity<>(deactivatedUser, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                throw new RuntimeException("User not found");
            }
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to deactivate user");
        }
    }

    /**
     * Activate user
     */
    @PutMapping("/{id}/activate")
    public ResponseEntity<UserEntity> activateUser(@PathVariable String id) {
        try {
            UserEntity activatedUser = userService.activateUser(id);
            return new ResponseEntity<>(activatedUser, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                throw new RuntimeException("User not found");
            }
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to activate user");
        }
    }

    /**
     * Update user admin flags
     */
    @PutMapping("/{id}/admin")
    public ResponseEntity<UserEntity> updateUserAdminFlags(
            @PathVariable String id, 
            @RequestBody Map<String, Boolean> adminFlags) {
        try {
            Boolean isAdmin = adminFlags.get("admin");
            Boolean isSuperAdmin = adminFlags.get("superAdmin");
            
            if (isAdmin == null || isSuperAdmin == null) {
                throw new RuntimeException("Both admin and superAdmin flags are required");
            }
            
            UserEntity updatedUser = userService.updateUserAdminFlags(id, isAdmin, isSuperAdmin);
            return new ResponseEntity<>(updatedUser, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                throw new RuntimeException("User not found");
            }
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to update user admin flags");
        }
    }

    /**
     * Search users by username
     */
    @GetMapping("/org/{orgId}/search/username")
    public ResponseEntity<List<UserEntity>> searchUsersByUsername(
            @PathVariable String orgId, @RequestParam String username) {
        try {
            List<UserEntity> allUsers = userService.searchUsersByUsername(username);
            List<UserEntity> orgUsers = orgUserService.getOrganizationUsers(orgId);
            List<String> orgUserIds = orgUsers.stream().map(UserEntity::getId).collect(java.util.stream.Collectors.toList());
            List<UserEntity> filteredUsers = allUsers.stream()
                    .filter(user -> orgUserIds.contains(user.getId()))
                    .collect(java.util.stream.Collectors.toList());
            return new ResponseEntity<>(filteredUsers, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to search users");
        }
    }

    /**
     * Search users by email
     */
    @GetMapping("/org/{orgId}/search/email")
    public ResponseEntity<List<UserEntity>> searchUsersByEmail(
            @PathVariable String orgId, @RequestParam String email) {
        try {
            List<UserEntity> allUsers = userService.searchUsersByEmail(email);
            List<UserEntity> orgUsers = orgUserService.getOrganizationUsers(orgId);
            List<String> orgUserIds = orgUsers.stream().map(UserEntity::getId).collect(java.util.stream.Collectors.toList());
            List<UserEntity> filteredUsers = allUsers.stream()
                    .filter(user -> orgUserIds.contains(user.getId()))
                    .collect(java.util.stream.Collectors.toList());
            return new ResponseEntity<>(filteredUsers, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to search users");
        }
    }

    /**
     * Check if user exists by username
     */
    @GetMapping("/exists/username/{username}")
    public ResponseEntity<Boolean> checkUserExistsByUsername(@PathVariable String username) {
        try {
            boolean exists = userService.existsByUsername(username);
            return new ResponseEntity<>(exists, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to check user existence");
        }
    }

    /**
     * Get organizations for a user
     */
    @GetMapping("/{userId}/organizations")
    public ResponseEntity<List<OrganisationEntity>> getUserOrganizations(@PathVariable String userId) {
        try {
            System.out.println("Fetching organizations for user: " + userId);
            List<OrganisationEntity> organizations = orgUserService.getUserOrganizations(userId);
            System.out.println("Found " + organizations.size() + " organizations for user: " + userId);
            return new ResponseEntity<>(organizations, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Error fetching organizations for user " + userId + ": " + e.getMessage());
            throw new RuntimeException("Failed to retrieve user organizations");
        }
    }

    /**
     * Check if user exists by email
     */
    @GetMapping("/exists/email/{email}")
    public ResponseEntity<Boolean> checkUserExistsByEmail(@PathVariable String email) {
        try {
            boolean exists = userService.existsByEmail(email);
            return new ResponseEntity<>(exists, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to check user existence");
        }
    }
}
