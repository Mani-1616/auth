package com.dsh.auth.controller;

import com.dsh.auth.entity.OrgUserEntity;
import com.dsh.auth.entity.OrganisationEntity;
import com.dsh.auth.entity.RolesEntity;
import com.dsh.auth.entity.UserEntity;
import com.dsh.auth.service.OrgUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/org-users")
public class OrgUserController {

    @Autowired
    private OrgUserService orgUserService;

    /**
     * Add user to an organization
     */
    @PostMapping("/add")
    public ResponseEntity<OrgUserEntity> addUserToOrganization(
            @RequestParam String userId,
            @RequestParam String orgId,
            @RequestParam String invitedBy) {
        try {
            OrgUserEntity orgUser = orgUserService.addUserToOrganization(userId, orgId, invitedBy);
            return new ResponseEntity<>(orgUser, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to add user to organization");
        }
    }

    /**
     * Remove user from an organization
     */
    @DeleteMapping("/remove")
    public ResponseEntity<Void> removeUserFromOrganization(
            @RequestParam String userId,
            @RequestParam String orgId) {
        try {
            orgUserService.removeUserFromOrganization(userId, orgId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove user from organization");
        }
    }

    /**
     * Get all organizations for a user
     */
    @GetMapping("/user/{userId}/organizations")
    public ResponseEntity<List<OrganisationEntity>> getUserOrganizations(@PathVariable String userId) {
        try {
            List<OrganisationEntity> organizations = orgUserService.getUserOrganizations(userId);
            return new ResponseEntity<>(organizations, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user organizations");
        }
    }

    /**
     * Get all users in an organization
     */
    @GetMapping("/org/{orgId}/users")
    public ResponseEntity<List<UserEntity>> getOrganizationUsers(@PathVariable String orgId) {
        try {
            List<UserEntity> users = orgUserService.getOrganizationUsers(orgId);
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve organization users");
        }
    }

    /**
     * Check if user is a member of an organization
     */
    @GetMapping("/check-membership")
    public ResponseEntity<Boolean> checkUserMembership(
            @RequestParam String userId, @RequestParam String orgId) {
        try {
            boolean isMember = orgUserService.isUserMemberOfOrganization(userId, orgId);
            return new ResponseEntity<>(isMember, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to check membership");
        }
    }

    /**
     * Get organization-user relationship details
     */
    @GetMapping("/relationship")
    public ResponseEntity<OrgUserEntity> getOrgUserRelationship(
            @RequestParam String userId, @RequestParam String orgId) {
        try {
            var relationship = orgUserService.getOrgUserRelationship(userId, orgId);
            return relationship.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve relationship");
        }
    }

    /**
     * Update user's last access time in an organization
     */
    @PutMapping("/update-last-access")
    public ResponseEntity<OrgUserEntity> updateLastAccess(
            @RequestParam String userId, @RequestParam String orgId) {
        try {
            OrgUserEntity updatedOrgUser = orgUserService.updateLastAccess(userId, orgId);
            return new ResponseEntity<>(updatedOrgUser, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to update last access");
        }
    }

    /**
     * Get user roles through group memberships in an organization
     */
    @GetMapping("/user/{userId}/org/{orgId}/roles")
    public ResponseEntity<List<RolesEntity>> getUserRolesInOrganization(
            @PathVariable String userId, @PathVariable String orgId) {
        try {
            List<RolesEntity> roles = orgUserService.getUserRolesInOrganization(userId, orgId);
            return new ResponseEntity<>(roles, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user roles");
        }
    }

    /**
     * Get users by role in an organization (through group memberships)
     */
    @GetMapping("/org/{orgId}/users/role/{roleName}")
    public ResponseEntity<List<UserEntity>> getUsersByRoleInOrganization(
            @PathVariable String orgId, @PathVariable String roleName) {
        try {
            List<UserEntity> users = orgUserService.getUsersByRoleInOrganization(orgId, roleName);
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve users by role");
        }
    }

    /**
     * Get organizations by user role (through group memberships)
     */
    @GetMapping("/user/{userId}/organizations/role/{roleName}")
    public ResponseEntity<List<OrganisationEntity>> getOrganizationsByUserRole(
            @PathVariable String userId, @PathVariable String roleName) {
        try {
            List<OrganisationEntity> organizations = orgUserService.getOrganizationsByUserRole(userId, roleName);
            return new ResponseEntity<>(organizations, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve organizations by role");
        }
    }

    /**
     * Bulk add users to an organization
     */
    @PostMapping("/bulk-add")
    public ResponseEntity<List<OrgUserEntity>> bulkAddUsersToOrganization(
            @RequestParam String orgId,
            @RequestParam String invitedBy,
            @RequestBody List<String> userIds) {
        try {
            List<OrgUserEntity> orgUsers = orgUserService.bulkAddUsersToOrganization(userIds, orgId, invitedBy);
            return new ResponseEntity<>(orgUsers, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to add users to organization");
        }
    }

    /**
     * Bulk remove users from an organization
     */
    @DeleteMapping("/bulk-remove")
    public ResponseEntity<Void> bulkRemoveUsersFromOrganization(
            @RequestParam String orgId,
            @RequestBody List<String> userIds) {
        try {
            orgUserService.bulkRemoveUsersFromOrganization(userIds, orgId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove users from organization");
        }
    }

    /**
     * Remove all organization memberships for a user
     */
    @DeleteMapping("/user/{userId}/all-organizations")
    public ResponseEntity<Void> removeAllUserOrganizations(@PathVariable String userId) {
        try {
            orgUserService.removeAllUserOrganizations(userId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove user organization memberships");
        }
    }

    /**
     * Remove all users from an organization
     */
    @DeleteMapping("/org/{orgId}/all-users")
    public ResponseEntity<Void> removeAllOrganizationUsers(@PathVariable String orgId) {
        try {
            orgUserService.removeAllOrganizationUsers(orgId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove organization users");
        }
    }

    /**
     * Get all organization-user relationships for an organization
     */
    @GetMapping("/org/{orgId}/relationships")
    public ResponseEntity<List<OrgUserEntity>> getOrgUserRelationshipsByOrgId(@PathVariable String orgId) {
        try {
            List<OrgUserEntity> relationships = orgUserService.getOrgUserRelationshipsByOrgId(orgId);
            return new ResponseEntity<>(relationships, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve organization relationships");
        }
    }

    /**
     * Get all organization-user relationships for a user
     */
    @GetMapping("/user/{userId}/relationships")
    public ResponseEntity<List<OrgUserEntity>> getOrgUserRelationshipsByUserId(@PathVariable String userId) {
        try {
            List<OrgUserEntity> relationships = orgUserService.getOrgUserRelationshipsByUserId(userId);
            return new ResponseEntity<>(relationships, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user relationships");
        }
    }
} 