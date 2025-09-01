package com.dsh.auth.controller;

import com.dsh.auth.entity.GroupsEntity;
import com.dsh.auth.entity.UserEntity;
import com.dsh.auth.entity.UserGroupEntity;
import com.dsh.auth.service.UserGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user-groups")
public class UserGroupController {

    @Autowired
    private UserGroupService userGroupService;

    /**
     * Assign user to a group
     */
    @PostMapping("/assign")
    public ResponseEntity<UserGroupEntity> assignUserToGroup(
            @RequestParam String userId,
            @RequestParam String groupId,
            @RequestParam String orgId,
            @RequestParam String assignedBy) {
        try {
            UserGroupEntity assignment = userGroupService.assignUserToGroup(userId, groupId, orgId, assignedBy);
            return new ResponseEntity<>(assignment, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to assign user to group");
        }
    }

    /**
     * Unassign user from a group
     */
    @DeleteMapping("/unassign")
    public ResponseEntity<Void> unassignUserFromGroup(
            @RequestParam String userId,
            @RequestParam String groupId) {
        try {
            userGroupService.unassignUserFromGroup(userId, groupId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to unassign user from group");
        }
    }

    /**
     * Get all groups for a user
     */
    @GetMapping("/user/{userId}/groups")
    public ResponseEntity<List<GroupsEntity>> getUserGroups(@PathVariable String userId) {
        try {
            List<GroupsEntity> groups = userGroupService.getUserGroups(userId);
            return new ResponseEntity<>(groups, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user groups");
        }
    }

    /**
     * Get all groups for a user in a specific organization
     */
    @GetMapping("/user/{userId}/org/{orgId}/groups")
    public ResponseEntity<List<GroupsEntity>> getUserGroupsByOrgId(
            @PathVariable String userId, @PathVariable String orgId) {
        try {
            List<GroupsEntity> groups = userGroupService.getUserGroupsByOrgId(userId, orgId);
            return new ResponseEntity<>(groups, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user groups");
        }
    }

    /**
     * Get all users in a group
     */
    @GetMapping("/group/{groupId}/users")
    public ResponseEntity<List<UserEntity>> getGroupUsers(@PathVariable String groupId) {
        try {
            List<UserEntity> users = userGroupService.getGroupUsers(groupId);
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve group users");
        }
    }

    /**
     * Get all users in a group for a specific organization
     */
    @GetMapping("/group/{groupId}/org/{orgId}/users")
    public ResponseEntity<List<UserEntity>> getGroupUsersByOrgId(
            @PathVariable String groupId, @PathVariable String orgId) {
        try {
            List<UserEntity> users = userGroupService.getGroupUsersByOrgId(groupId, orgId);
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve group users");
        }
    }

    /**
     * Check if user is assigned to a group
     */
    @GetMapping("/check-assignment")
    public ResponseEntity<Boolean> checkUserGroupAssignment(
            @RequestParam String userId, @RequestParam String groupId) {
        try {
            boolean isAssigned = userGroupService.isUserAssignedToGroup(userId, groupId);
            return new ResponseEntity<>(isAssigned, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to check assignment");
        }
    }

    /**
     * Get user-group assignment details
     */
    @GetMapping("/assignment")
    public ResponseEntity<UserGroupEntity> getUserGroupAssignment(
            @RequestParam String userId, @RequestParam String groupId) {
        try {
            var assignment = userGroupService.getUserGroupAssignment(userId, groupId);
            return assignment.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve assignment");
        }
    }

    /**
     * Get all user-group assignments for an organization
     */
    @GetMapping("/org/{orgId}/assignments")
    public ResponseEntity<List<UserGroupEntity>> getUserGroupAssignmentsByOrgId(@PathVariable String orgId) {
        try {
            List<UserGroupEntity> assignments = userGroupService.getUserGroupAssignmentsByOrgId(orgId);
            return new ResponseEntity<>(assignments, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve assignments");
        }
    }

    /**
     * Bulk assign users to a group
     */
    @PostMapping("/bulk-assign")
    public ResponseEntity<List<UserGroupEntity>> bulkAssignUsersToGroup(
            @RequestParam String groupId,
            @RequestParam String orgId,
            @RequestParam String assignedBy,
            @RequestBody List<String> userIds) {
        try {
            List<UserGroupEntity> assignments = userGroupService.bulkAssignUsersToGroup(userIds, groupId, orgId, assignedBy);
            return new ResponseEntity<>(assignments, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to assign users to group");
        }
    }

    /**
     * Bulk unassign users from a group
     */
    @DeleteMapping("/bulk-unassign")
    public ResponseEntity<Void> bulkUnassignUsersFromGroup(
            @RequestParam String groupId,
            @RequestBody List<String> userIds) {
        try {
            userGroupService.bulkUnassignUsersFromGroup(userIds, groupId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to unassign users from group");
        }
    }

    /**
     * Remove all group assignments for a user
     */
    @DeleteMapping("/user/{userId}/all-assignments")
    public ResponseEntity<Void> removeAllUserAssignments(@PathVariable String userId) {
        try {
            userGroupService.removeAllUserAssignments(userId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove user assignments");
        }
    }

    /**
     * Remove all user assignments for a group
     */
    @DeleteMapping("/group/{groupId}/all-assignments")
    public ResponseEntity<Void> removeAllGroupAssignments(@PathVariable String groupId) {
        try {
            userGroupService.removeAllGroupAssignments(groupId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove group assignments");
        }
    }
}
