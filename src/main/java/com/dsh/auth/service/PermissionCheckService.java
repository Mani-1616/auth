package com.dsh.auth.service;

import com.dsh.auth.entity.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
public class PermissionCheckService {

    @Autowired
    private GroupService groupService;

    @Autowired
    private ResourceSetService resourceSetService;

    @Autowired
    private UserGroupService userGroupService;

    @Autowired
    private UserService userService;

    @Autowired
    private OrgUserService orgUserService;

    @Autowired
    private ResourceSetMappingService resourceSetMappingService;

    /**
     * Check if user has permission for a specific resource based on resource set permissions
     * @param userId User ID
     * @param orgId Organization ID
     * @param resourceId Resource ID to check
     * @param resourceType Resource type
     * @param requiredPermission Required permission level
     * @return true if user has permission, false otherwise
     */
    public boolean hasPermission(String userId, String orgId, String resourceId, ResourceType resourceType, PermissionLevel requiredPermission) {
        // Check special admin scenarios first
        if (hasSpecialAdminAccess(userId, orgId, resourceType, requiredPermission)) {
            return true;
        }
        
        // Get user's groups - this should be the groups the user is actually assigned to
        List<GroupsEntity> userGroups = getUserGroups(userId, orgId);
        
        // Check if any group has the required permission for the resource
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if resource set matches the resource type
                        if (resourceSet.getResourceType() == resourceType) {
                            boolean hasAccess = false;
                            
                            if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                                // For ALL type: check permission level directly
                                hasAccess = hasSufficientPermission(resourceAccess.getPermissionLevel(), requiredPermission);
                            } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                                // For SELECTED type: check if resource is mapped to this resource set
                                List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(
                                    resourceSet.getId(), resourceType);
                                
                                boolean isResourceMapped = mappings.stream()
                                    .anyMatch(mapping -> mapping.getResourceId().equals(resourceId));
                                
                                if (isResourceMapped) {
                                    // Check if permission level is sufficient
                                    hasAccess = hasSufficientPermission(resourceAccess.getPermissionLevel(), requiredPermission);
                                }
                            }
                            
                            if (hasAccess) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        
        return false;
    }

    /**
     * Check if user has permission for any resource of a specific type in an organization based on resource set permissions
     * @param userId User ID
     * @param orgId Organization ID
     * @param resourceType Resource type
     * @param requiredPermission Required permission level
     * @return true if user has permission, false otherwise
     */
    public boolean hasPermissionForResourceType(String userId, String orgId, ResourceType resourceType, PermissionLevel requiredPermission) {
        // Check special admin scenarios first
        if (hasSpecialAdminAccess(userId, orgId, resourceType, requiredPermission)) {
            return true;
        }
        
        // Get user's groups - this should be the groups the user is actually assigned to
        List<GroupsEntity> userGroups = getUserGroups(userId, orgId);
        
        // Check if any group has the required permission for the resource type
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if resource set matches the resource type
                        if (resourceSet.getResourceType() == resourceType) {
                            // For resource type permission, we check if the user has any access to this resource type
                            // This includes both ALL and SELECTED resource sets
                            if (hasSufficientPermission(resourceAccess.getPermissionLevel(), requiredPermission)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        
        return false;
    }

    /**
     * Check if user has permission for resource sets with ALL selection type for a specific resource type
     * @param userId User ID
     * @param orgId Organization ID
     * @param resourceType Resource type
     * @param requiredPermission Required permission level
     * @return true if user has permission, false otherwise
     */
    public boolean hasPermissionForResourceSetWithAllSelectionType(String userId, String orgId, ResourceType resourceType, PermissionLevel requiredPermission) {
        // Check special admin scenarios first
        if (hasSpecialAdminAccess(userId, orgId, resourceType, requiredPermission)) {
            return true;
        }
        
        // Get user's groups - this should be the groups the user is actually assigned to
        List<GroupsEntity> userGroups = getUserGroups(userId, orgId);
        
        // Check if any group has the required permission for resource sets with ALL selection type
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if resource set matches the resource type and has ALL selection type
                        if (resourceSet.getResourceType() == resourceType && 
                            resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                            
                            // Check if permission level is sufficient
                            if (hasSufficientPermission(resourceAccess.getPermissionLevel(), requiredPermission)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        
        return false;
    }

    /**
     * Get user's groups based on user-group assignments
     * 
     * @param userId User ID
     * @param orgId Organization ID
     * @return List of groups the user belongs to
     */
    private List<GroupsEntity> getUserGroups(String userId, String orgId) {
        return userGroupService.getUserGroupsByOrgId(userId, orgId);
    }

    /**
     * Check if user has special admin access based on portal admin or org admin status
     * @param userId User ID
     * @param orgId Organization ID
     * @param resourceType Resource type
     * @param requiredPermission Required permission level
     * @return true if user has special admin access, false otherwise
     */
    public boolean hasSpecialAdminAccess(String userId, String orgId, ResourceType resourceType, PermissionLevel requiredPermission) {
        try {
            // Get user entity to check admin flags
            Optional<UserEntity> userOpt = userService.getUserById(userId);
            if (userOpt.isEmpty()) {
                return false;
            }
            UserEntity user = userOpt.get();

            // Check portal super admin and portal admin flags
            boolean isPortalSuperAdmin = user.isSuperAdmin();
            boolean isPortalAdmin = user.isAdmin();

            // Portal Super Admin and Portal Admin can do anything on any resource (no restrictions)
            if (isPortalSuperAdmin || isPortalAdmin) {
                return hasSufficientPermission(PermissionLevel.ADMIN, requiredPermission);
            }

            // Check if user is org admin
            if (!isPortalSuperAdmin && !isPortalAdmin) {
                boolean isOrgAdmin = isUserOrgAdmin(userId, orgId);
                if (isOrgAdmin && hasSufficientPermission(PermissionLevel.ADMIN, requiredPermission)) {
                    // Org admin gets ADMIN permission for resource sets of type "ALL" in their orgs
                    List<ResourceSetEntity> orgResourceSets = resourceSetService.getResourceSetsByOrgId(orgId);
                    return orgResourceSets.stream()
                            .anyMatch(rs -> rs.getResourceType() == resourceType && 
                                           rs.getResourceSelectionType() == ResourceSelectionType.ALL);
                }
            }

            return false;
        } catch (Exception e) {
            // Log error and return false to fall back to regular permission checking
            System.err.println("Error checking special admin access: " + e.getMessage());
            return false;
        }
    }

    /**
     * Check if user is an org admin based on their group permissions
     * @param userId User ID
     * @param orgId Organization ID
     * @return true if user is org admin, false otherwise
     */
    private boolean isUserOrgAdmin(String userId, String orgId) {
        List<GroupsEntity> userGroups = getUserGroups(userId, orgId);
        
        for (GroupsEntity group : userGroups) {
            if (group.getRoles() != null) {
                for (RolesEntity role : group.getRoles()) {
                    if (role.getPermissions() != null) {
                        for (PermissionsEntity permission : role.getPermissions()) {
                            if ("org.admin".equals(permission.getName())) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * Check if permission level is sufficient for required permission
     */
    private boolean hasSufficientPermission(PermissionLevel userPermission, PermissionLevel requiredPermission) {
        switch (userPermission) {
            case ADMIN:
                return true; // ADMIN has all permissions
            case DELETE:
                return requiredPermission == PermissionLevel.DELETE || 
                       requiredPermission == PermissionLevel.WRITE || 
                       requiredPermission == PermissionLevel.READ;
            case WRITE:
                return requiredPermission == PermissionLevel.WRITE || 
                       requiredPermission == PermissionLevel.READ;
            case READ:
                return requiredPermission == PermissionLevel.READ;
            case NONE:
            default:
                return false;
        }
    }

    /**
     * Check if user has permission for resource sets with SELECTED selection type for a specific resource type and resource
     * @param userId User ID
     * @param orgId Organization ID
     * @param resourceId Resource ID to check
     * @param resourceType Resource type
     * @param requiredPermission Required permission level
     * @return true if user has permission, false otherwise
     */
    public boolean hasPermissionForResourceSetWithSelectedSelectionType(String userId, String orgId, String resourceId, ResourceType resourceType, PermissionLevel requiredPermission) {
        // Check special admin scenarios first
        if (hasSpecialAdminAccess(userId, orgId, resourceType, requiredPermission)) {
            return true;
        }
        
        // Get user's groups - this should be the groups the user is actually assigned to
        List<GroupsEntity> userGroups = getUserGroups(userId, orgId);
        
        // Check if any group has the required permission for resource sets with SELECTED selection type
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if resource set matches the resource type and has SELECTED selection type
                        if (resourceSet.getResourceType() == resourceType && 
                            resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                            
                            // Check if the specific resource is mapped to this resource set
                            List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(
                                resourceSet.getId(), resourceType);
                            
                            boolean isResourceMapped = mappings.stream()
                                .anyMatch(mapping -> mapping.getResourceId().equals(resourceId));
                            
                            if (isResourceMapped) {
                                // Check if permission level is sufficient
                                if (hasSufficientPermission(resourceAccess.getPermissionLevel(), requiredPermission)) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }
        
        return false;
    }
}
