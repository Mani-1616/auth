package com.dsh.auth.service;

import com.dsh.auth.entity.*;
import com.dsh.auth.repository.OrgUserEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class OrgUserService {

    @Autowired
    private OrgUserEntityRepository orgUserRepository;

    @Autowired
    private UserService userService;

    @Autowired
    @Lazy
    private OrganisationService organisationService;

    @Autowired
    private UserGroupService userGroupService;

    @Autowired
    private GroupService groupService;

    /**
     * Add user to an organization
     */
    public OrgUserEntity addUserToOrganization(String userId, String orgId, String invitedBy) {
        // Check if user exists
        Optional<UserEntity> user = userService.getUserById(userId);
        if (user.isEmpty()) {
            throw new RuntimeException("User not found with id: " + userId);
        }

        // Check if organization exists
        Optional<OrganisationEntity> org = organisationService.getOrganisationById(orgId);
        if (org.isEmpty()) {
            throw new RuntimeException("Organization not found with id: " + orgId);
        }

        // Check if user is already a member of this organization
        if (orgUserRepository.existsByUserIdAndOrgId(userId, orgId)) {
            throw new RuntimeException("User is already a member of this organization");
        }

        // Create organization-user relationship
        OrgUserEntity orgUser = OrgUserEntity.builder()
                .userId(userId)
                .orgId(orgId)
                .joinedAt(LocalDateTime.now())
                .invitedBy(invitedBy)
                .build();

        return orgUserRepository.save(orgUser);
    }

    /**
     * Remove user from an organization
     */
    public void removeUserFromOrganization(String userId, String orgId) {
        Optional<OrgUserEntity> orgUser = orgUserRepository.findByUserIdAndOrgId(userId, orgId);
        if (orgUser.isPresent()) {
            OrgUserEntity orgUserEntity = orgUser.get();
            orgUserRepository.delete(orgUserEntity);
            
            // Also remove user from all groups in this organization
            userGroupService.removeAllUserAssignmentsInOrganization(userId, orgId);
        } else {
            throw new RuntimeException("User is not a member of this organization");
        }
    }

    /**
     * Get all organizations for a user
     */
    public List<OrganisationEntity> getUserOrganizations(String userId) {
        // First check if user is portal admin or portal super admin
        Optional<UserEntity> userOpt = userService.getUserById(userId);
        if (userOpt.isPresent()) {
            UserEntity user = userOpt.get();
            
            // If user is portal admin or portal super admin, return all organizations
            if (user.isAdmin() || user.isSuperAdmin()) {
                return organisationService.getAllOrganisations();
            }
        }
        
        // For regular users, return only organizations they are members of
        List<OrgUserEntity> orgUsers = orgUserRepository.findByUserId(userId);

        return orgUsers.stream()
                .map(orgUser -> organisationService.getOrganisationById(orgUser.getOrgId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    /**
     * Get all users in an organization
     */
    public List<UserEntity> getOrganizationUsers(String orgId) {
        List<OrgUserEntity> orgUsers = orgUserRepository.findByOrgId(orgId);

        return orgUsers.stream()
                .map(orgUser -> userService.getUserById(orgUser.getUserId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    /**
     * Get organization-user relationship details
     */
    public Optional<OrgUserEntity> getOrgUserRelationship(String userId, String orgId) {
        return orgUserRepository.findByUserIdAndOrgId(userId, orgId);
    }

    /**
     * Check if user is a member of an organization
     */
    public boolean isUserMemberOfOrganization(String userId, String orgId) {
        return orgUserRepository.existsByUserIdAndOrgId(userId, orgId);
    }

    /**
     * Update user's last access time in an organization
     */
    public OrgUserEntity updateLastAccess(String userId, String orgId) {
        Optional<OrgUserEntity> orgUser = orgUserRepository.findByUserIdAndOrgId(userId, orgId);
        if (orgUser.isPresent()) {
            OrgUserEntity orgUserEntity = orgUser.get();
            return orgUserRepository.save(orgUserEntity);
        } else {
            throw new RuntimeException("User is not a member of this organization");
        }
    }

    /**
     * Get user roles through group memberships in an organization
     */
    public List<RolesEntity> getUserRolesInOrganization(String userId, String orgId) {
        List<GroupsEntity> userGroups = userGroupService.getUserGroupsByOrgId(userId, orgId);

        return userGroups.stream()
                .filter(group -> group.getRoles() != null)
                .flatMap(group -> group.getRoles().stream())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Get users by role in an organization (through group memberships)
     */
    public List<UserEntity> getUsersByRoleInOrganization(String orgId, String roleName) {
        // Get all users in the organization
        List<UserEntity> orgUsers = getOrganizationUsers(orgId);

        return orgUsers.stream()
                .filter(user -> {
                    List<RolesEntity> userRoles = getUserRolesInOrganization(user.getId(), orgId);
                    return userRoles.stream()
                            .anyMatch(role -> role.getName().equals(roleName));
                })
                .collect(Collectors.toList());
    }

    /**
     * Get organizations by user role (through group memberships)
     */
    public List<OrganisationEntity> getOrganizationsByUserRole(String userId, String roleName) {
        List<OrganisationEntity> userOrgs = getUserOrganizations(userId);

        return userOrgs.stream()
                .filter(org -> {
                    List<RolesEntity> userRoles = getUserRolesInOrganization(userId, org.getId());
                    return userRoles.stream()
                            .anyMatch(role -> role.getName().equals(roleName));
                })
                .collect(Collectors.toList());
    }

    /**
     * Bulk add users to an organization
     */
    public List<OrgUserEntity> bulkAddUsersToOrganization(List<String> userIds, String orgId, String invitedBy) {
        // Check if organization exists
        Optional<OrganisationEntity> org = organisationService.getOrganisationById(orgId);
        if (org.isEmpty()) {
            throw new RuntimeException("Organization not found with id: " + orgId);
        }

        List<OrgUserEntity> orgUsers = userIds.stream()
                .filter(userId -> !orgUserRepository.existsByUserIdAndOrgId(userId, orgId))
                .map(userId -> OrgUserEntity.builder()
                        .userId(userId)
                        .orgId(orgId)
                        .joinedAt(LocalDateTime.now())
                        .invitedBy(invitedBy)
                        .build())
                .collect(Collectors.toList());

        return orgUserRepository.saveAll(orgUsers);
    }

    /**
     * Bulk remove users from an organization
     */
    public void bulkRemoveUsersFromOrganization(List<String> userIds, String orgId) {
        List<OrgUserEntity> orgUsers = orgUserRepository.findByOrgId(orgId);

        orgUsers.stream()
                .filter(orgUser -> userIds.contains(orgUser.getUserId()))
                .forEach(orgUser -> {
                    orgUserRepository.save(orgUser);
                });
    }

    /**
     * Remove all organization memberships for a user
     */
    public void removeAllUserOrganizations(String userId) {
        List<OrgUserEntity> orgUsers = orgUserRepository.findByUserId(userId);
        orgUsers.forEach(orgUser -> {
            orgUserRepository.delete(orgUser);
        });
    }

    /**
     * Remove all users from an organization
     */
    public void removeAllOrganizationUsers(String orgId) {
        List<OrgUserEntity> orgUsers = orgUserRepository.findByOrgId(orgId);
        orgUsers.forEach(orgUser -> {
            orgUserRepository.delete(orgUser);
        });
    }

    /**
     * Get all organization-user relationships for an organization
     */
    public List<OrgUserEntity> getOrgUserRelationshipsByOrgId(String orgId) {
        return orgUserRepository.findByOrgId(orgId);
    }

    /**
     * Get all organization-user relationships for a user
     */
    public List<OrgUserEntity> getOrgUserRelationshipsByUserId(String userId) {
        return orgUserRepository.findByUserId(userId);
    }
}
