package com.dsh.auth.controller;

import com.dsh.auth.dto.UserCompactResponse;
import com.dsh.auth.entity.*;
import com.dsh.auth.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/user-compact")
public class UserCompactController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserGroupService userGroupService;

    @Autowired
    private OrgUserService orgUserService;

    @Autowired
    private PermissionCheckService permissionCheckService;

    @Autowired
    private ResourceSetService resourceSetService;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private OrganisationService organisationService;

        /**
     * Get user compact information including permissions and resource access
     */
    @GetMapping
    public ResponseEntity<UserCompactResponse> getUserCompact(
            @RequestParam String userId,
            @RequestParam List<String> orgIds) {
        try {
            // Get user entity to check admin flags
            Optional<UserEntity> userOpt = userService.getUserById(userId);
            if (userOpt.isEmpty()) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            UserEntity user = userOpt.get();

            // Calculate admin flags (from entity flags only)
            boolean[] adminFlags = calculateAdminFlags(user);
            boolean isPortalSuperAdmin = adminFlags[0];
            boolean isPortalAdmin = adminFlags[1];
            
            // Apply hierarchical admin logic
            // Portal Super Admin automatically gets Portal Admin privileges
            if (isPortalSuperAdmin) {
                isPortalAdmin = true;
            }
            

            
            // Build org details
            Map<String, UserCompactResponse.OrgDetails> orgDetails = buildOrgDetails(userId, orgIds, isPortalSuperAdmin, isPortalAdmin);
            
            UserCompactResponse response = UserCompactResponse.builder()
                    .userId(userId)
                    .portalSuperAdmin(isPortalSuperAdmin)
                    .portalAdmin(isPortalAdmin)
                    .orgs(orgDetails)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve user compact information: " + e.getMessage());
        }
    }



    /**
     * Calculate admin flags based on entity flags only
     */
    private boolean[] calculateAdminFlags(UserEntity user) {
        boolean isPortalSuperAdmin = user.isSuperAdmin();
        boolean isPortalAdmin = user.isAdmin();
        
        return new boolean[]{isPortalSuperAdmin, isPortalAdmin};
    }

    /**
     * Build organization details for the user with special admin scenarios
     */
    private Map<String, UserCompactResponse.OrgDetails> buildOrgDetails(String userId, List<String> orgIds, boolean isPortalSuperAdmin, boolean isPortalAdmin) {
        Map<String, UserCompactResponse.OrgDetails> orgDetailsMap = new HashMap<>();

        for (String orgId : orgIds) {
            // Check if user belongs to this organization
            boolean isUserInOrg = orgUserService.isUserMemberOfOrganization(userId, orgId);
            
            // Get organization name first (regardless of access)
            String orgName = "Unknown Organization";
            try {
                Optional<OrganisationEntity> orgOpt = organisationService.getOrganisationById(orgId);
                if (orgOpt.isPresent()) {
                    OrganisationEntity org = orgOpt.get();
                    orgName = org.getDisplayName() != null ? org.getDisplayName() : org.getName();
                }
            } catch (Exception e) {
                // If organization not found, keep the default name
            }

            // For Portal Super Admin and Portal Admin, they get access to all orgs regardless of membership
            if (!isUserInOrg && !isPortalSuperAdmin && !isPortalAdmin) {
                // User doesn't belong to this organization and is not a portal admin, create empty details
                orgDetailsMap.put(orgId, UserCompactResponse.OrgDetails.builder()
                        .orgId(orgId)
                        .orgName(orgName)
                        .orgAdmin(false)
                        .permissions(new ArrayList<>())
                        .resourceAccess(new ArrayList<>())
                        .build());
                continue;
            }

            // Get user's groups in this organization
            List<GroupsEntity> userGroups = userGroupService.getUserGroupsByOrgId(userId, orgId);
            
            // Collect all permissions from user's groups
            Set<String> permissions = new HashSet<>();
            List<UserCompactResponse.ResourceAccessInfo> resourceAccess = new ArrayList<>();

            // Check if user is org admin first
            boolean isOrgAdmin = false;
            for (GroupsEntity group : userGroups) {
                // Collect permissions from roles
                if (group.getRoles() != null) {
                    for (RolesEntity role : group.getRoles()) {
                        if (role.getPermissions() != null) {
                            for (PermissionsEntity permission : role.getPermissions()) {
                                permissions.add(permission.getName());
                            }
                        }
                    }
                }
            }
            isOrgAdmin = permissions.contains("org.admin");

            // Handle special scenarios based on admin levels in hierarchical order
            if (isPortalSuperAdmin) {
                // Portal Super Admin: return all permissions for all orgs
                permissions.clear(); // Clear existing permissions to avoid duplicates
                permissions.addAll(getAllPermissionNames());
                // For portal super admin, get resource sets for this specific org
                resourceAccess.addAll(getResourceSetsWithAdminAccessForOrg(orgId));
                isOrgAdmin = true;
            } else if (isPortalAdmin) {
                // Portal Admin: return all permissions except portal.super-admin
                permissions.clear(); // Clear existing permissions to avoid duplicates
                permissions.addAll(getAllPermissionNamesExceptSuperAdmin());
                // For portal admin, get resource sets for this specific org
                resourceAccess.addAll(getResourceSetsWithAdminAccessForOrg(orgId));
                isOrgAdmin = true;
            } else if (isOrgAdmin) {
                // Org Admin: add all permissions for this org except portal.super-admin & portal.admin
                permissions.clear(); // Clear existing permissions to avoid duplicates
                permissions.addAll(getAllPermissionNamesExceptPortalAdmins());
                // Add all resource sets of selection type "ALL" with admin access for this org
                resourceAccess.addAll(getResourceSetsWithAdminAccessForOrg(orgId));
            } else {
                // Regular user - collect resource access from groups
                for (GroupsEntity group : userGroups) {
                    // Collect resource access
                    if (group.getResourceAccesses() != null) {
                        for (ResourceAccess access : group.getResourceAccesses()) {
                            resourceAccess.add(UserCompactResponse.ResourceAccessInfo.builder()
                                    .resourceSetId(access.getResourceSetId())
                                    .permissionLevel(access.getPermissionLevel().name())
                                    .build());
                        }
                    }
                }
            }



            orgDetailsMap.put(orgId, UserCompactResponse.OrgDetails.builder()
                    .orgId(orgId)
                    .orgName(orgName)
                    .orgAdmin(isOrgAdmin)
                    .permissions(new ArrayList<>(permissions))
                    .resourceAccess(resourceAccess)
                    .build());
        }

        return orgDetailsMap;
    }

    /**
     * Get all permission names
     */
    private Set<String> getAllPermissionNames() {
        List<PermissionsEntity> allPermissions = permissionService.getAllPermissions();
        return allPermissions.stream()
                .map(PermissionsEntity::getName)
                .collect(Collectors.toSet());
    }

    /**
     * Get all permission names except portal.super-admin
     */
    private Set<String> getAllPermissionNamesExceptSuperAdmin() {
        List<PermissionsEntity> allPermissions = permissionService.getAllPermissions();
        return allPermissions.stream()
                .map(PermissionsEntity::getName)
                .filter(name -> !"portal.super-admin".equals(name))
                .collect(Collectors.toSet());
    }

    /**
     * Get all permission names except portal.super-admin and portal.admin
     */
    private Set<String> getAllPermissionNamesExceptPortalAdmins() {
        List<PermissionsEntity> allPermissions = permissionService.getAllPermissions();
        return allPermissions.stream()
                .map(PermissionsEntity::getName)
                .filter(name -> !"portal.super-admin".equals(name) && !"portal.admin".equals(name))
                .collect(Collectors.toSet());
    }

    /**
     * Get resource sets with admin access for a specific organization (selection type "ALL")
     */
    private List<UserCompactResponse.ResourceAccessInfo> getResourceSetsWithAdminAccessForOrg(String orgId) {
        List<ResourceSetEntity> orgResourceSets = resourceSetService.getResourceSetsByOrgId(orgId);
        return orgResourceSets.stream()
                .filter(rs -> ResourceSelectionType.ALL.equals(rs.getResourceSelectionType()))
                .map(rs -> UserCompactResponse.ResourceAccessInfo.builder()
                        .resourceSetId(rs.getId())
                        .permissionLevel(PermissionLevel.ADMIN.name())
                        .build())
                .collect(Collectors.toList());
    }
} 