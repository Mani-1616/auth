package com.dsh.auth.controller;

import com.dsh.auth.entity.PermissionsEntity;
import com.dsh.auth.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    @Autowired
    private PermissionService permissionService;

    /**
     * Create a new permission
     */
    @PostMapping
    public ResponseEntity<PermissionsEntity> createPermission(@RequestBody PermissionsEntity permission) {
        try {
            PermissionsEntity createdPermission = permissionService.createPermission(permission);
            return new ResponseEntity<>(createdPermission, HttpStatus.CREATED);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create permission");
        }
    }

    /**
     * Get all permissions
     */
    @GetMapping
    public ResponseEntity<List<PermissionsEntity>> getAllPermissions() {
        List<PermissionsEntity> permissions = permissionService.getAllPermissions();
        return new ResponseEntity<>(permissions, HttpStatus.OK);
    }

    /**
     * Get permission by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<PermissionsEntity> getPermissionById(@PathVariable String id) {
        Optional<PermissionsEntity> permission = permissionService.getPermissionById(id);
        return permission.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Get permission by name
     */
    @GetMapping("/name/{name}")
    public ResponseEntity<PermissionsEntity> getPermissionByName(@PathVariable String name) {
        Optional<PermissionsEntity> permission = permissionService.getPermissionByName(name);
        return permission.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Update permission
     */
    @PutMapping("/{id}")
    public ResponseEntity<PermissionsEntity> updatePermission(@PathVariable String id,
                                                             @RequestBody PermissionsEntity permissionDetails) {
        try {
            PermissionsEntity updatedPermission = permissionService.updatePermission(id, permissionDetails);
            return new ResponseEntity<>(updatedPermission, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Permission not found");
        }
    }

    /**
     * Delete permission
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePermission(@PathVariable String id) {
        try {
            permissionService.deletePermission(id);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Permission not found");
        }
    }

    /**
     * Check if permission exists by name
     */
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> checkPermissionExists(@PathVariable String name) {
        boolean exists = permissionService.existsByName(name);
        return new ResponseEntity<>(exists, HttpStatus.OK);
    }
}
