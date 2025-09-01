package com.dsh.auth.service;

import com.dsh.auth.entity.RolesEntity;
import com.dsh.auth.repository.RolesEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RoleService {

    @Autowired
    private RolesEntityRepository roleRepository;

    /**
     * Create a new role
     */
    public RolesEntity createRole(RolesEntity role) {
        return roleRepository.save(role);
    }

    /**
     * Get all roles
     */
    public List<RolesEntity> getAllRoles() {
        return roleRepository.findAll();
    }

    /**
     * Get role by ID
     */
    public Optional<RolesEntity> getRoleById(String id) {
        return roleRepository.findById(id);
    }

    /**
     * Get role by name
     */
    public Optional<RolesEntity> getRoleByName(String name) {
        return roleRepository.findByName(name);
    }

    /**
     * Get roles by organization ID
     */
    public List<RolesEntity> getRolesByOrgId(String orgId) {
        return roleRepository.findByOrgId(orgId);
    }

    /**
     * Get custom roles
     */
    public List<RolesEntity> getCustomRoles() {
        return roleRepository.findByIsCustomRole(true);
    }

    /**
     * Get custom roles by organization ID
     */
    public List<RolesEntity> getCustomRolesByOrgId(String orgId) {
        return roleRepository.findByOrgIdAndIsCustomRole(orgId, true);
    }

    /**
     * Update role
     */
    public RolesEntity updateRole(String id, RolesEntity roleDetails) {
        Optional<RolesEntity> existingRole = roleRepository.findById(id);
        if (existingRole.isPresent()) {
            RolesEntity role = existingRole.get();
            role.setName(roleDetails.getName());
            role.setDescription(roleDetails.getDescription());
            role.setCustomRole(roleDetails.isCustomRole());
            role.setOrgId(roleDetails.getOrgId());
            role.setPermissions(roleDetails.getPermissions());
            return roleRepository.save(role);
        }
        throw new RuntimeException("Role not found with id: " + id);
    }

    /**
     * Delete role
     */
    public void deleteRole(String id) {
        if (roleRepository.existsById(id)) {
            roleRepository.deleteById(id);
        } else {
            throw new RuntimeException("Role not found with id: " + id);
        }
    }

    public void deleteRolesByOrgId(String orgId) {
        List<RolesEntity> roles = roleRepository.findByOrgId(orgId);
        roleRepository.deleteAll(roles);
    }


    /**
     * Check if role exists by name
     */
    public boolean existsByName(String name) {
        return roleRepository.existsByName(name);
    }

    /**
     * Create role if it doesn't exist
     */
    public RolesEntity createRoleIfNotExists(String name, String description, boolean isCustomRole, String orgId) {
        Optional<RolesEntity> existingRole = roleRepository.findByName(name);
        if (existingRole.isPresent()) {
            return existingRole.get();
        }
        
        RolesEntity newRole = RolesEntity.builder()
                .name(name)
                .description(description)
                .isCustomRole(isCustomRole)
                .orgId(orgId)
                .build();
        
        return createRole(newRole);
    }
}
