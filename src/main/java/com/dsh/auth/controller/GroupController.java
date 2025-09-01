package com.dsh.auth.controller;

import com.dsh.auth.entity.GroupsEntity;
import com.dsh.auth.entity.RolesEntity;
import com.dsh.auth.service.GroupService;
import com.dsh.auth.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    @Autowired
    private GroupService groupService;

    @Autowired
    private RoleService roleService;

    /**
     * Create a new group
     */
    @PostMapping
    public ResponseEntity<GroupsEntity> createGroup(@RequestBody GroupsEntity group) {
        try {
            GroupsEntity createdGroup = groupService.createGroup(group);
            return new ResponseEntity<>(createdGroup, HttpStatus.CREATED);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create group");
        }
    }

    /**
     * Get all groups
     */
    @GetMapping
    public ResponseEntity<List<GroupsEntity>> getAllGroups() {
        List<GroupsEntity> groups = groupService.getAllGroups();
        return new ResponseEntity<>(groups, HttpStatus.OK);
    }

    /**
     * Get group by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<GroupsEntity> getGroupById(@PathVariable String id) {
        Optional<GroupsEntity> group = groupService.getGroupById(id);
        return group.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Get group by name
     */
    @GetMapping("/name/{name}")
    public ResponseEntity<GroupsEntity> getGroupByName(@PathVariable String name) {
        Optional<GroupsEntity> group = groupService.getGroupByName(name);
        return group.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Get groups by organization ID
     */
    @GetMapping("/org/{orgId}")
    public ResponseEntity<List<GroupsEntity>> getGroupsByOrgId(@PathVariable String orgId) {
        List<GroupsEntity> groups = groupService.getGroupsByOrgId(orgId);
        return new ResponseEntity<>(groups, HttpStatus.OK);
    }

    /**
     * Get default groups
     */
    @GetMapping("/default")
    public ResponseEntity<List<GroupsEntity>> getDefaultGroups() {
        List<GroupsEntity> groups = groupService.getDefaultGroups();
        return new ResponseEntity<>(groups, HttpStatus.OK);
    }

    /**
     * Get default groups by organization ID
     */
    @GetMapping("/default/org/{orgId}")
    public ResponseEntity<List<GroupsEntity>> getDefaultGroupsByOrgId(@PathVariable String orgId) {
        List<GroupsEntity> groups = groupService.getDefaultGroupsByOrgId(orgId);
        return new ResponseEntity<>(groups, HttpStatus.OK);
    }

    /**
     * Get custom groups (non-default)
     */
    @GetMapping("/custom")
    public ResponseEntity<List<GroupsEntity>> getCustomGroups() {
        List<GroupsEntity> groups = groupService.getCustomGroups();
        return new ResponseEntity<>(groups, HttpStatus.OK);
    }

    /**
     * Get custom groups by organization ID
     */
    @GetMapping("/custom/org/{orgId}")
    public ResponseEntity<List<GroupsEntity>> getCustomGroupsByOrgId(@PathVariable String orgId) {
        List<GroupsEntity> groups = groupService.getCustomGroupsByOrgId(orgId);
        return new ResponseEntity<>(groups, HttpStatus.OK);
    }

    /**
     * Update group
     */
    @PutMapping("/{id}")
    public ResponseEntity<GroupsEntity> updateGroup(@PathVariable String id, 
                                                                   @RequestBody GroupsEntity groupDetails) {
        try {
                    // Check if the group is a default group
        Optional<GroupsEntity> existingGroup = groupService.getGroupById(id);
        if (existingGroup.isPresent() && existingGroup.get().isDefaultGroup()) {
            throw new RuntimeException("Cannot edit default groups. Only users can be added/removed from default groups.");
        }
            
            GroupsEntity updatedGroup = groupService.updateGroup(id, groupDetails);
            return new ResponseEntity<>(updatedGroup, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("Cannot edit default groups")) {
                throw new RuntimeException(e.getMessage());
            }
            throw new RuntimeException("Group not found");
        }
    }

    /**
     * Delete group
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGroup(@PathVariable String id) {
        try {
                    // Check if the group is a default group
        Optional<GroupsEntity> existingGroup = groupService.getGroupById(id);
        if (existingGroup.isPresent() && existingGroup.get().isDefaultGroup()) {
            throw new RuntimeException("Cannot delete default groups. Only users can be added/removed from default groups.");
        }
            
            groupService.deleteGroup(id);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("Cannot delete default groups")) {
                throw new RuntimeException(e.getMessage());
            }
            throw new RuntimeException("Group not found");
        }
    }

    /**
     * Check if group exists by name
     */
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> checkGroupExists(@PathVariable String name) {
        boolean exists = groupService.existsByName(name);
        return new ResponseEntity<>(exists, HttpStatus.OK);
    }

    /**
     * Get roles for group management (available roles and current group roles)
     */
    @GetMapping("/{groupId}/roles")
    public ResponseEntity<Map<String, List<RolesEntity>>> getGroupRoles(@PathVariable String groupId) {
        try {
            Optional<GroupsEntity> group = groupService.getGroupById(groupId);
            if (!group.isPresent()) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }

            String orgId = group.get().getOrgId();
            List<RolesEntity> allOrgRoles = roleService.getRolesByOrgId(orgId);
            List<RolesEntity> currentGroupRoles = group.get().getRoles() != null ? group.get().getRoles() : new ArrayList<>();

            // Get available roles (roles not in the group)
            List<String> currentRoleIds = currentGroupRoles.stream()
                    .map(RolesEntity::getId)
                    .collect(Collectors.toList());
            
            List<RolesEntity> availableRoles = allOrgRoles.stream()
                    .filter(role -> !currentRoleIds.contains(role.getId()))
                    .collect(Collectors.toList());

            Map<String, List<RolesEntity>> result = new HashMap<>();
            result.put("availableRoles", availableRoles);
            result.put("currentRoles", currentGroupRoles);

            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get group roles: " + e.getMessage());
        }
    }

    /**
     * Update group roles
     */
    @PutMapping("/{groupId}/roles")
    public ResponseEntity<GroupsEntity> updateGroupRoles(@PathVariable String groupId, 
                                                        @RequestBody Map<String, List<String>> roleIds) {
        try {
            Optional<GroupsEntity> group = groupService.getGroupById(groupId);
            if (!group.isPresent()) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }

            // Check if the group is a default group
            if (group.get().isDefaultGroup()) {
                throw new RuntimeException("Cannot edit roles for default groups");
            }

            List<String> newRoleIds = roleIds.get("roleIds");
            if (newRoleIds == null) {
                throw new RuntimeException("roleIds field is required");
            }

            // Get the roles by IDs
            List<RolesEntity> newRoles = newRoleIds.stream()
                    .map(roleId -> roleService.getRoleById(roleId))
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .collect(Collectors.toList());

            // Update the group with new roles
            GroupsEntity groupToUpdate = group.get();
            groupToUpdate.setRoles(newRoles);
            
            GroupsEntity updatedGroup = groupService.updateGroup(groupId, groupToUpdate);
            return new ResponseEntity<>(updatedGroup, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to update group roles: " + e.getMessage());
        }
    }
} 