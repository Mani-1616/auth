package com.dsh.auth.service;

import com.dsh.auth.entity.UserEntity;
import com.dsh.auth.repository.UserEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserEntityRepository userRepository;

    @Autowired
    @Lazy
    private OrgUserService orgUserService;

    @Autowired
    @Lazy
    private UserGroupService userGroupService;

    /**
     * Get all users
     */
    public List<UserEntity> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Create a new user
     */
    public UserEntity createUser(UserEntity user) {
        // Check if user with same username already exists
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("User with username '" + user.getUsername() + "' already exists");
        }

        // Check if user with same email already exists
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("User with email '" + user.getEmail() + "' already exists");
        }

        // Save user (no extra fields set, as entity does not support them)
        return userRepository.save(user);
    }



    /**
     * Get user by ID
     */
    public Optional<UserEntity> getUserById(String id) {
        return userRepository.findById(id);
    }

    /**
     * Get user by username
     */
    public Optional<UserEntity> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * Get user by email
     */
    public Optional<UserEntity> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    /**
     * Update user
     */
    public UserEntity updateUser(String id, UserEntity userDetails) {
        Optional<UserEntity> existingUser = userRepository.findById(id);
        if (existingUser.isPresent()) {
            UserEntity user = existingUser.get();
            // Only update fields that exist in UserEntity
            if (userDetails.getUsername() != null) {
                user.setUsername(userDetails.getUsername());
            }
            if (userDetails.getEmail() != null) {
                user.setEmail(userDetails.getEmail());
            }
            if (userDetails.getFirstName() != null) {
                user.setFirstName(userDetails.getFirstName());
            }
            if (userDetails.getLastName() != null) {
                user.setLastName(userDetails.getLastName());
            }
            // Handle admin flags - these are boolean primitives, so we always update them
            user.setAdmin(userDetails.isAdmin());
            user.setSuperAdmin(userDetails.isSuperAdmin());
            return userRepository.save(user);
        }
        throw new RuntimeException("User not found with id: " + id);
    }

    /**
     * Delete user
     */
    public void deleteUser(String id) {
        if (userRepository.existsById(id)) {
            // Remove all organization memberships for this user
            orgUserService.removeAllUserOrganizations(id);
            
            // Remove all group assignments for this user
            userGroupService.removeAllUserAssignments(id);
            
            // Delete the user
            userRepository.deleteById(id);
        } else {
            throw new RuntimeException("User not found with id: " + id);
        }
    }

    /**
     * Deactivate user
     */
    public UserEntity deactivateUser(String id) {
        throw new UnsupportedOperationException("Deactivate user is not supported: missing 'active' field in UserEntity");
    }

    /**
     * Activate user
     */
    public UserEntity activateUser(String id) {
        throw new UnsupportedOperationException("Activate user is not supported: missing 'active' field in UserEntity");
    }

    /**
     * Update last login time
     */
    public UserEntity updateLastLogin(String id) {
        throw new UnsupportedOperationException("Update last login is not supported: missing 'lastLoginAt' field in UserEntity");
    }

    /**
     * Search users by username
     */
    public List<UserEntity> searchUsersByUsername(String username) {
        return userRepository.findByUsernameContainingIgnoreCase(username);
    }

    /**
     * Search users by email
     */
    public List<UserEntity> searchUsersByEmail(String email) {
        return userRepository.findByEmailContainingIgnoreCase(email);
    }

    /**
     * Check if user exists by username
     */
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    /**
     * Check if user exists by email
     */
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    /**
     * Update user admin flags only
     */
    public UserEntity updateUserAdminFlags(String id, Boolean isAdmin, Boolean isSuperAdmin) {
        Optional<UserEntity> existingUser = userRepository.findById(id);
        if (existingUser.isPresent()) {
            UserEntity user = existingUser.get();
            user.setAdmin(isAdmin);
            user.setSuperAdmin(isSuperAdmin);
            return userRepository.save(user);
        }
        throw new RuntimeException("User not found with id: " + id);
    }
}
