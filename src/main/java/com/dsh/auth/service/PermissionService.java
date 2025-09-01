package com.dsh.auth.service;

import com.dsh.auth.entity.PermissionsEntity;
import com.dsh.auth.repository.PermissionEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PermissionService {

    @Autowired
    private PermissionEntityRepository permissionRepository;

    /**
     * Create a new permission
     */
    public PermissionsEntity createPermission(PermissionsEntity permission) {
        return permissionRepository.save(permission);
    }

    /**
     * Get all permissions
     */
    public List<PermissionsEntity> getAllPermissions() {
        return permissionRepository.findAll();
    }

    /**
     * Get permission by ID
     */
    public Optional<PermissionsEntity> getPermissionById(String id) {
        return permissionRepository.findById(id);
    }

    /**
     * Get permission by name
     */
    public Optional<PermissionsEntity> getPermissionByName(String name) {
        return permissionRepository.findByName(name);
    }

    /**
     * Update permission
     */
    public PermissionsEntity updatePermission(String id, PermissionsEntity permissionDetails) {
        Optional<PermissionsEntity> existingPermission = permissionRepository.findById(id);
        if (existingPermission.isPresent()) {
            PermissionsEntity permission = existingPermission.get();
            permission.setName(permissionDetails.getName());
            permission.setDescription(permissionDetails.getDescription());
            return permissionRepository.save(permission);
        }
        throw new RuntimeException("Permission not found with id: " + id);
    }

    /**
     * Delete permission
     */
    public void deletePermission(String id) {
        if (permissionRepository.existsById(id)) {
            permissionRepository.deleteById(id);
        } else {
            throw new RuntimeException("Permission not found with id: " + id);
        }
    }

    /**
     * Check if permission exists by name
     */
    public boolean existsByName(String name) {
        return permissionRepository.findByName(name).isPresent();
    }

    /**
     * Create permission if it doesn't exist
     */
    public PermissionsEntity createPermissionIfNotExists(String name, String description) {
        Optional<PermissionsEntity> existingPermission = permissionRepository.findByName(name);
        if (existingPermission.isPresent()) {
            return existingPermission.get();
        }
        
        PermissionsEntity newPermission = PermissionsEntity.builder()
                .name(name)
                .description(description)
                .build();
        
        return createPermission(newPermission);
    }
}
