package com.dsh.auth.service;

import com.dsh.auth.entity.*;
import com.dsh.auth.repository.OrganisationEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
public class OrganisationService {

    @Autowired
    private OrganisationEntityRepository organisationRepository;

    @Autowired
    private ResourceSetService resourceSetService;

    @Autowired
    private GroupService groupService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    @Lazy
    private OrgUserService orgUserService;

    @Autowired
    @Lazy
    private GatewayService gatewayService;

    @Autowired
    @Lazy
    private DigitalContentsService digitalContentsService;

    @Autowired
    @Lazy
    private UserGroupService userGroupService;
    @Autowired
    private ResourceSetMappingService resourceSetMappingService;

    /**
     * Create a new organisation with default resource sets and groups
     */
    public OrganisationEntity createOrganisation(OrganisationEntity organisation) {
        try {
            // Check if organisation with same name already exists
            if (organisationRepository.existsByName(organisation.getName())) {
                throw new RuntimeException("Organisation with name '" + organisation.getName() + "' already exists");
            }

            // Save the organisation first
            OrganisationEntity savedOrganisation = organisationRepository.save(organisation);

            // Create default resource sets and groups
            createDefaultResourceSetsAndGroups(savedOrganisation.getId());

            return savedOrganisation;
        } catch (Exception e) {
            // Log the error for debugging
            System.err.println("Error creating organisation: " + e.getMessage());
            e.printStackTrace();

            // Re-throw with more context
            throw new RuntimeException("Failed to create organisation: " + e.getMessage(), e);
        }
    }

    /**
     * Get all organisations
     */
    public List<OrganisationEntity> getAllOrganisations() {
        return organisationRepository.findAll();
    }

    /**
     * Get organisation by ID
     */
    public Optional<OrganisationEntity> getOrganisationById(String id) {
        return organisationRepository.findById(id);
    }

    /**
     * Get organisation by name
     */
    public Optional<OrganisationEntity> getOrganisationByName(String name) {
        return organisationRepository.findByName(name);
    }

    /**
     * Update organisation
     */
    public OrganisationEntity updateOrganisation(String id, OrganisationEntity organisationDetails) {
        Optional<OrganisationEntity> existingOrganisation = organisationRepository.findById(id);
        if (existingOrganisation.isPresent()) {
            OrganisationEntity organisation = existingOrganisation.get();
            organisation.setName(organisationDetails.getName());
            organisation.setDisplayName(organisationDetails.getDisplayName());
            return organisationRepository.save(organisation);
        }
        throw new RuntimeException("Organisation not found with id: " + id);
    }

    /**
     * Delete organisation
     */
    public void deleteOrganisation(String id) {
        if (organisationRepository.existsById(id)) {
            try {
                // Delete all gateways for this organization
                gatewayService.deleteGatewaysByOrgId(id);
                
                // Delete all digital contents for this organization
                digitalContentsService.deleteDigitalContentsByOrgId(id);
                
                // Remove all organization users before deleting the organization
                orgUserService.removeAllOrganizationUsers(id);
                
                // Delete user-group assignments for this organization
                userGroupService.deleteUserGroupAssignmentsByOrgId(id);
                
                // Delete roles, resource sets, and groups
                roleService.deleteRolesByOrgId(id);
                groupService.deleteGroupsByOrgId(id);
                resourceSetService.deleteResourceSetsByOrgId(id);

                // Finally delete the organization
                organisationRepository.deleteById(id);
            } catch (Exception e) {
                // Log the error for debugging
                System.err.println("Error deleting organisation " + id + ": " + e.getMessage());
                e.printStackTrace();
                throw new RuntimeException("Failed to delete organisation: " + e.getMessage(), e);
            }
        } else {
            throw new RuntimeException("Organisation not found with id: " + id);
        }
    }

    /**
     * Check if organisation exists by name
     */
    public boolean existsByName(String name) {
        return organisationRepository.existsByName(name);
    }

    /**
     * Create default resource sets and groups for an organisation
     */
    private void createDefaultResourceSetsAndGroups(String orgId) {
        try {
            // Create 3 resource sets
            ResourceSetEntity gatewayResourceSet = createResourceSet(orgId, "ALL-GATEWAY-RESOURCE-SET", ResourceSelectionType.ALL, ResourceType.GATEWAY);
            ResourceSetEntity digitalProductResourceSet = createResourceSet(orgId, "ALL-DIGITAL-CONTENT-RESOURCE-SET", ResourceSelectionType.ALL, ResourceType.DIGITAL_CONTENT);
            ResourceSetEntity externalUserResourceSet = createResourceSet(orgId, "EXTERNAL-USER-RESOURCE-SET", ResourceSelectionType.SELECTED, ResourceType.DIGITAL_CONTENT);

            // Create 4 default groups with their roles and resource access
            createOrgAdminGroup(orgId);
            createGatewayManagerGroup(orgId);
            createContentManagerGroup(orgId);
            createInternalUserGroup(orgId);
            createExternalUserGroup(orgId);
        } catch (Exception e) {
            System.err.println("Error creating default resource sets and groups: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to create default resource sets and groups: " + e.getMessage(), e);
        }
    }

    /**
     * Create a resource set
     */
    private ResourceSetEntity createResourceSet(String orgId, String name, ResourceSelectionType selectionType, ResourceType resourceType) {
        return resourceSetService.createResourceSet(name, orgId, selectionType, resourceType);
    }

    /**
     * Create ORG-ADMIN-GROUP
     */
    private void createOrgAdminGroup(String orgId) {
        // Create or get the GATEWAY-MANAGER role
        RolesEntity orgAdminRole = createRole("ORG-ADMIN",
                "Org admin role with admin access to all resources in the org",
                false, orgId,
                Arrays.asList("content.admin", "content.viewer", "gateway.admin", "gateway.viewer", "org.admin"));

        // Get resource sets for this org
        ResourceSetEntity gatewayResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-GATEWAY-RESOURCE-SET"))
                .findFirst().orElse(null);
        ResourceSetEntity digitalContentResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-DIGITAL-CONTENT-RESOURCE-SET"))
                .findFirst().orElse(null);

        // Create resource accesses
        List<ResourceAccess> resourceAccesses = new ArrayList<>();

        if (gatewayResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(gatewayResourceSet.getId())
                    .permissionLevel(PermissionLevel.ADMIN)
                    .build());
        }
        if (digitalContentResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(digitalContentResourceSet.getId())
                    .permissionLevel(PermissionLevel.ADMIN)
                    .build());
        }

        // Create the group
        GroupsEntity gatewayManagerGroup = GroupsEntity.builder()
                .name("ORG-ADMIN-GROUP")
                .orgId(orgId)
                .defaultGroup(true)
                .roles(Arrays.asList(orgAdminRole))
                .resourceAccesses(resourceAccesses)
                .build();

        groupService.createGroup(gatewayManagerGroup);
    }


    /**
     * Create GATEWAY-MANAGER-GROUP with admin access
     */
    private void createGatewayManagerGroup(String orgId) {
        // Create or get the GATEWAY-MANAGER role
        RolesEntity gatewayManagerRole = createRole("GATEWAY-MANAGER",
                "Gateway Manager role with admin access to gateway, API, and digital product resources",
                false, orgId,
                Arrays.asList("content.admin", "content.viewer", "gateway.admin", "gateway.viewer"));

        // Get resource sets for this org
        ResourceSetEntity gatewayResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-GATEWAY-RESOURCE-SET"))
                .findFirst().orElse(null);
        ResourceSetEntity digitalContentResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-DIGITAL-CONTENT-RESOURCE-SET"))
                .findFirst().orElse(null);

        // Create resource accesses
        List<ResourceAccess> resourceAccesses = new ArrayList<>();

        if (gatewayResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(gatewayResourceSet.getId())
                    .permissionLevel(PermissionLevel.ADMIN)
                    .build());
        }
        if (digitalContentResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(digitalContentResourceSet.getId())
                    .permissionLevel(PermissionLevel.ADMIN)
                    .build());
        }

        // Create the group
        GroupsEntity gatewayManagerGroup = GroupsEntity.builder()
                .name("GATEWAY-MANAGER-GROUP")
                .orgId(orgId)
                .defaultGroup(true)
                .roles(Arrays.asList(gatewayManagerRole))
                .resourceAccesses(resourceAccesses)
                .build();

        groupService.createGroup(gatewayManagerGroup);
    }

    /**
     * Create CONTENT-MANAGER-GROUP with admin access
     */
    private void createContentManagerGroup(String orgId) {
        // Create or get the CONTENT-MANAGER role
        RolesEntity contentManagerRole = createRole("CONTENT-MANAGER",
                "Content Manager role with admin access to API and digital product resources",
                false, orgId,
                Arrays.asList("content.admin", "content.viewer", "gateway.viewer"));

        // Get resource sets for this org
        ResourceSetEntity gatewayResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-GATEWAY-RESOURCE-SET"))
                .findFirst().orElse(null);

        ResourceSetEntity digitalContentResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-DIGITAL-CONTENT-RESOURCE-SET"))
                .findFirst().orElse(null);


        // Create resource accesses
        List<ResourceAccess> resourceAccesses = new ArrayList<>();
        if (digitalContentResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(digitalContentResourceSet.getId())
                    .permissionLevel(PermissionLevel.ADMIN)
                    .build());
        }

        if (gatewayResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(gatewayResourceSet.getId())
                    .permissionLevel(PermissionLevel.READ)
                    .build());
        }

        // Create the group
        GroupsEntity contentManagerGroup = GroupsEntity.builder()
                .name("CONTENT-MANAGER-GROUP")
                .orgId(orgId)
                .defaultGroup(true)
                .roles(Arrays.asList(contentManagerRole))
                .resourceAccesses(resourceAccesses)
                .build();

        groupService.createGroup(contentManagerGroup);
    }

    /**
     * Create INTERNAL-USER-GROUP with read access
     */
    private void createInternalUserGroup(String orgId) {
        // Create or get the INTERNAL-USER role
        RolesEntity internalUserRole = createRole("INTERNAL-USER",
                "Internal User role with read access to API and digital product resources",
                false, orgId,
                Arrays.asList("content.viewer", "gateway.viewer"));

        // Get resource sets for this org
        ResourceSetEntity gatewayResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-GATEWAY-RESOURCE-SET"))
                .findFirst().orElse(null);

        ResourceSetEntity digitalContentResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.ALL) && rs.getName().equals("ALL-DIGITAL-CONTENT-RESOURCE-SET"))
                .findFirst().orElse(null);

        // Create resource accesses
        List<ResourceAccess> resourceAccesses = new ArrayList<>();
        if (digitalContentResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(digitalContentResourceSet.getId())
                    .permissionLevel(PermissionLevel.READ)
                    .build());
        }

        if (gatewayResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(gatewayResourceSet.getId())
                    .permissionLevel(PermissionLevel.READ)
                    .build());
        }

        // Create the group
        GroupsEntity internalUserGroup = GroupsEntity.builder()
                .name("INTERNAL-USER-GROUP")
                .orgId(orgId)
                .defaultGroup(true)
                .roles(Arrays.asList(internalUserRole))
                .resourceAccesses(resourceAccesses)
                .build();

        groupService.createGroup(internalUserGroup);
    }

    /**
     * Create EXTERNAL-USER-GROUP with read access
     */
    private void createExternalUserGroup(String orgId) {
        // Create or get the EXTERNAL-USER role
        RolesEntity externalUserRole = createRole("EXTERNAL-USER",
                "External User role with read access to resources with external visibility",
                false, orgId,
                Arrays.asList("content.viewer"));


        ResourceSetEntity digitalContentResourceSet = resourceSetService.getResourceSetsByOrgId(orgId).stream()
                .filter(rs -> rs.getResourceSelectionType().equals(ResourceSelectionType.SELECTED)
                              && rs.getName().equals("EXTERNAL-USER-RESOURCE-SET"))
                .findFirst().orElse(null);

        // Create resource accesses
        List<ResourceAccess> resourceAccesses = new ArrayList<>();
        if (digitalContentResourceSet != null) {
            resourceAccesses.add(ResourceAccess.builder()
                    .resourceSetId(digitalContentResourceSet.getId())
                    .permissionLevel(PermissionLevel.READ)
                    .build());
        }

        // Create the group
        GroupsEntity internalUserGroup = GroupsEntity.builder()
                .name("EXTERNAL-USER-GROUP")
                .orgId(orgId)
                .defaultGroup(true)
                .roles(Arrays.asList(externalUserRole))
                .resourceAccesses(resourceAccesses)
                .build();

        groupService.createGroup(internalUserGroup);
    }

    /**
     * Create role if it doesn't exist
     */
    private RolesEntity createRole(String roleName, String description, boolean isCustomRole, String orgId, List<String> permissionNames) {
        // Get permissions by names
        List<PermissionsEntity> permissions = new ArrayList<>();
        for (String permissionName : permissionNames) {
            Optional<PermissionsEntity> permission = permissionService.getPermissionByName(permissionName);
            permission.ifPresent(permissions::add);
        }

        // Create the role
        RolesEntity role = RolesEntity.builder()
                .name(roleName)
                .description(description)
                .isCustomRole(isCustomRole)
                .orgId(orgId)
                .permissions(permissions)
                .build();

        return roleService.createRole(role);
    }
} 