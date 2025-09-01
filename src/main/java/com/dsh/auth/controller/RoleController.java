package com.dsh.auth.controller;

import com.dsh.auth.entity.RolesEntity;
import com.dsh.auth.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    @Autowired
    private RoleService roleService;

    /**
     * Create a new role
     */
    @PostMapping
    public ResponseEntity<RolesEntity> createRole(@RequestBody RolesEntity role) {
        try {
            RolesEntity createdRole = roleService.createRole(role);
            return new ResponseEntity<>(createdRole, HttpStatus.CREATED);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create role");
        }
    }

    /**
     * Get all roles
     */
    @GetMapping
    public ResponseEntity<List<RolesEntity>> getAllRoles() {
        List<RolesEntity> roles = roleService.getAllRoles();
        return new ResponseEntity<>(roles, HttpStatus.OK);
    }

    /**
     * Get role by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<RolesEntity> getRoleById(@PathVariable String id) {
        Optional<RolesEntity> role = roleService.getRoleById(id);
        return role.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Get role by name
     */
    @GetMapping("/name/{name}")
    public ResponseEntity<RolesEntity> getRoleByName(@PathVariable String name) {
        Optional<RolesEntity> role = roleService.getRoleByName(name);
        return role.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Get roles by organization ID
     */
    @GetMapping("/org/{orgId}")
    public ResponseEntity<List<RolesEntity>> getRolesByOrgId(@PathVariable String orgId) {
        List<RolesEntity> roles = roleService.getRolesByOrgId(orgId);
        return new ResponseEntity<>(roles, HttpStatus.OK);
    }

    /**
     * Get custom roles
     */
    @GetMapping("/custom")
    public ResponseEntity<List<RolesEntity>> getCustomRoles() {
        List<RolesEntity> roles = roleService.getCustomRoles();
        return new ResponseEntity<>(roles, HttpStatus.OK);
    }

    /**
     * Get custom roles by organization ID
     */
    @GetMapping("/custom/org/{orgId}")
    public ResponseEntity<List<RolesEntity>> getCustomRolesByOrgId(@PathVariable String orgId) {
        List<RolesEntity> roles = roleService.getCustomRolesByOrgId(orgId);
        return new ResponseEntity<>(roles, HttpStatus.OK);
    }

    /**
     * Update role
     */
    @PutMapping("/{id}")
    public ResponseEntity<RolesEntity> updateRole(@PathVariable String id,
                                                                  @RequestBody RolesEntity roleDetails) {
        try {
            RolesEntity updatedRole = roleService.updateRole(id, roleDetails);
            return new ResponseEntity<>(updatedRole, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Role not found");
        }
    }

    /**
     * Delete role
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRole(@PathVariable String id) {
        try {
            roleService.deleteRole(id);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Role not found");
        }
    }

    /**
     * Check if role exists by name
     */
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> checkRoleExists(@PathVariable String name) {
        boolean exists = roleService.existsByName(name);
        return new ResponseEntity<>(exists, HttpStatus.OK);
    }
}
