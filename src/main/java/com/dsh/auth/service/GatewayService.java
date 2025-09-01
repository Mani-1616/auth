package com.dsh.auth.service;

import com.dsh.auth.entity.*;
import com.dsh.auth.repository.GatewayEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.HashSet;

@Service
public class GatewayService {

    @Autowired
    private GatewayEntityRepository gatewayRepository;

    @Autowired
    private ResourceSetService resourceSetService;

    @Autowired
    private PermissionCheckService permissionCheckService;

    @Autowired
    private GroupService groupService;

    @Autowired
    private ResourceSetMappingService resourceSetMappingService;

    @Autowired
    private UserGroupService userGroupService;



    /**
     * Create a new gateway
     */
    public GatewayEntity createGateway(GatewayEntity gateway, String userId) {
        System.out.println("Creating gateway: " + gateway.getName() + " for user: " + userId + " in org: " + gateway.getOrgId());
        
        // Check if user has permission to create gateways in org gateway resource set with ALL selection type
        boolean hasPermission = permissionCheckService.hasPermissionForResourceSetWithAllSelectionType(userId, gateway.getOrgId(), ResourceType.GATEWAY, PermissionLevel.WRITE);
        System.out.println("User has permission: " + hasPermission);
        
        if (!hasPermission) {
            throw new RuntimeException("User does not have permission to create gateways");
        }

        // Check if gateway with same name already exists in the org
        List<GatewayEntity> existingGateways = gatewayRepository.findByOrgId(gateway.getOrgId());
        boolean nameExists = existingGateways.stream()
                .anyMatch(existing -> existing.getName().equals(gateway.getName()));
        if (nameExists) {
            throw new RuntimeException("Gateway with name '" + gateway.getName() + "' already exists in this organization");
        }

        // Set the createdBy field
        gateway.setCreatedBy(userId);

        // Save the gateway
        GatewayEntity savedGateway = gatewayRepository.save(gateway);

        return savedGateway;
    }

    /**
     * Get all gateways for an organization
     */
    public List<GatewayEntity> getGatewaysByOrgId(String orgId, String userId) {
        return getGatewaysByOrgIdWithResourceSetFilter(orgId, userId);
    }

    /**
     * Get all gateways for multiple organizations that the user has access to
     * This method filters gateways based on the resource sets the user's groups have access to
     */
    public List<GatewayEntity> getGatewaysByOrgIds(List<String> orgIds, String userId) {
        List<GatewayEntity> allGateways = new ArrayList<>();
        
        for (String orgId : orgIds) {
            try {
                // Get user's accessible gateways for this organization based on resource sets
                List<GatewayEntity> orgGateways = getGatewaysByOrgIdWithResourceSetFilter(orgId, userId);
                allGateways.addAll(orgGateways);
            } catch (Exception e) {
                // Log the error but continue with other organizations
                System.err.println("Error getting gateways for org " + orgId + ": " + e.getMessage());
            }
        }
        
        return allGateways;
    }

    /**
     * Get gateways for an organization filtered by user's resource set access
     * This method ensures users only see gateways they have access to based on their group's resource sets
     * and special admin privileges (portal super admin, portal admin, org admin)
     */
    private List<GatewayEntity> getGatewaysByOrgIdWithResourceSetFilter(String orgId, String userId) {
        // Check for special admin scenarios first - portal super admin and portal admin can see all gateways
        if (permissionCheckService.hasSpecialAdminAccess(userId, orgId, ResourceType.GATEWAY, PermissionLevel.READ)) {
            // Admin users get access to all gateways in the organization
            return gatewayRepository.findByOrgId(orgId);
        }
        
        // Get user's groups in this organization
        List<GroupsEntity> userGroups = userGroupService.getUserGroupsByOrgId(userId, orgId);
        
        if (userGroups.isEmpty()) {
            // User has no groups in this organization, so no access
            return new ArrayList<>();
        }
        
        // Collect all gateway IDs that the user has access to through their groups
        Set<String> accessibleGatewayIds = new HashSet<>();
        
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if this is a gateway resource set
                        if (resourceSet.getResourceType() == ResourceType.GATEWAY) {
                            if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                                // ALL selection type means access to all gateways in the organization
                                List<GatewayEntity> allGateways = gatewayRepository.findByOrgId(orgId);
                                allGateways.forEach(gateway -> accessibleGatewayIds.add(gateway.getId()));
                            } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                                // SELECTED selection type means access only to specific gateways
                                List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(resourceSet.getId(), ResourceType.GATEWAY);
                                mappings.forEach(mapping -> accessibleGatewayIds.add(mapping.getResourceId()));
                            }
                        }
                    }
                }
            }
        }
        
        // If user has no accessible gateway IDs, return empty list
        if (accessibleGatewayIds.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Get all gateways and filter by accessible IDs
        List<GatewayEntity> allGateways = gatewayRepository.findByOrgId(orgId);
        return allGateways.stream()
                .filter(gateway -> accessibleGatewayIds.contains(gateway.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Get gateway by ID
     */
    public Optional<GatewayEntity> getGatewayById(String id, String userId) {
        Optional<GatewayEntity> gateway = gatewayRepository.findById(id);
        if (gateway.isPresent()) {
            String orgId = gateway.get().getOrgId();
            // Check if user has permission to read gateways in this organization
            if (!permissionCheckService.hasPermission(userId, orgId, gateway.get().getId(), ResourceType.GATEWAY, PermissionLevel.READ)) {
                throw new RuntimeException("User does not have permission to read gateways");
            }
        }
        return gateway;
    }

    /**
     * Update gateway
     */
    public GatewayEntity updateGateway(String id, GatewayEntity gatewayDetails, String userId) {
        Optional<GatewayEntity> existingGateway = gatewayRepository.findById(id);
        if (existingGateway.isPresent()) {
            GatewayEntity gateway = existingGateway.get();
            String orgId = gateway.getOrgId();
            
            // Check if user has permission to update gateways in this organization
            if (!permissionCheckService.hasPermission(userId, orgId, gateway.getId(), ResourceType.GATEWAY, PermissionLevel.WRITE)) {
                throw new RuntimeException("User does not have permission to update gateways");
            }

            // Update fields
            gateway.setName(gatewayDetails.getName());
            gateway.setDescription(gatewayDetails.getDescription());
            gateway.setUrl(gatewayDetails.getUrl());

            return gatewayRepository.save(gateway);
        }
        throw new RuntimeException("Gateway not found with id: " + id);
    }

    /**
     * Delete gateway
     */
    public void deleteGateway(String id, String userId) {
        Optional<GatewayEntity> gateway = gatewayRepository.findById(id);
        if (gateway.isPresent()) {
            String orgId = gateway.get().getOrgId();
            
            // Check if user has permission to delete gateways in this organization
            if (!permissionCheckService.hasPermission(userId, orgId, gateway.get().getId(), ResourceType.GATEWAY, PermissionLevel.DELETE)) {
                throw new RuntimeException("User does not have permission to delete gateways");
            }

            // Remove gateway from resource set
            removeGatewayFromResourceSet(gateway.get());

            // Delete the gateway
            gatewayRepository.deleteById(id);
        } else {
            throw new RuntimeException("Gateway not found with id: " + id);
        }
    }

    /**
     * Search gateways by name with resource set filtering
     */
    public List<GatewayEntity> searchGatewaysByName(String orgId, String name, String userId) {
        // Check for special admin scenarios first - portal super admin and portal admin can see all gateways
        if (permissionCheckService.hasSpecialAdminAccess(userId, orgId, ResourceType.GATEWAY, PermissionLevel.READ)) {
            // Admin users get access to all gateways in the organization
            return gatewayRepository.findByOrgIdAndNameContainingIgnoreCase(orgId, name);
        }
        
        // Get user's groups in this organization
        List<GroupsEntity> userGroups = userGroupService.getUserGroupsByOrgId(userId, orgId);
        
        if (userGroups.isEmpty()) {
            // User has no groups in this organization, so no access
            return new ArrayList<>();
        }
        
        // Collect all gateway IDs that the user has access to through their groups
        Set<String> accessibleGatewayIds = new HashSet<>();
        
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if this is a gateway resource set
                        if (resourceSet.getResourceType() == ResourceType.GATEWAY) {
                            if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                                // ALL selection type means access to all gateways in the organization
                                // For search, we'll get all gateways and filter by name later
                                List<GatewayEntity> allGateways = gatewayRepository.findByOrgId(orgId);
                                allGateways.forEach(gateway -> accessibleGatewayIds.add(gateway.getId()));
                            } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                                // SELECTED selection type means access only to specific gateways
                                List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(resourceSet.getId(), ResourceType.GATEWAY);
                                mappings.forEach(mapping -> accessibleGatewayIds.add(mapping.getResourceId()));
                            }
                        }
                    }
                }
            }
        }
        
        // If user has no accessible gateway IDs, return empty list
        if (accessibleGatewayIds.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Get all gateways that match the name search and filter by accessible IDs
        List<GatewayEntity> matchingGateways = gatewayRepository.findByOrgIdAndNameContainingIgnoreCase(orgId, name);
        return matchingGateways.stream()
                .filter(gateway -> accessibleGatewayIds.contains(gateway.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Delete all gateways for an organization (used for cascading delete)
     */
    public void deleteGatewaysByOrgId(String orgId) {
        List<GatewayEntity> gateways = gatewayRepository.findByOrgId(orgId);
        
        for (GatewayEntity gateway : gateways) {
            try {
                // Remove gateway from resource set
                removeGatewayFromResourceSet(gateway);
                // Delete the gateway
                gatewayRepository.deleteById(gateway.getId());
            } catch (Exception e) {
                // Log the error but continue with other gateways
                System.err.println("Failed to delete gateway " + gateway.getId() + ": " + e.getMessage());
            }
        }
    }

    /**
     * Add gateway to the corresponding resource set
     */
    private void addGatewayToResourceSet(GatewayEntity gateway) {
        try {
            // Find the gateway resource set for this organization
            List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(
                    gateway.getOrgId(), ResourceType.GATEWAY);

            for (ResourceSetEntity resourceSet : resourceSets) {
                if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                    resourceSetService.addResourceToResourceSet(resourceSet.getId(), gateway.getId());
                }
            }
        } catch (Exception e) {
            // Log the error but don't fail the gateway creation
            System.err.println("Failed to add gateway to resource set: " + e.getMessage());
        }
    }

    /**
     * Remove gateway from the corresponding resource set
     */
    private void removeGatewayFromResourceSet(GatewayEntity gateway) {
        try {
            // Find the gateway resource set for this organization
            List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(
                    gateway.getOrgId(), ResourceType.GATEWAY);

            for (ResourceSetEntity resourceSet : resourceSets) {
                if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                    resourceSetService.removeResourceFromResourceSet(resourceSet.getId(), gateway.getId());
                }
            }
        } catch (Exception e) {
            // Log the error but don't fail the gateway deletion
            System.err.println("Failed to remove gateway from resource set: " + e.getMessage());
        }
    }

    // ===== GROUP RESOURCE MANAGEMENT METHODS (No User Permissions Required) =====

    /**
     * Get all gateways for an organization (for group resource management)
     * This method is used for group resource management and doesn't require user permissions
     */
    public List<GatewayEntity> getGatewaysByOrgIdForGroupResources(String orgId) {
        System.out.println("Getting gateways for group resources, orgId: " + orgId);
        return gatewayRepository.findByOrgId(orgId);
    }

    /**
     * Get all gateways for multiple organizations (for group resource management)
     * This method is used for group resource management and doesn't require user permissions
     */
    public List<GatewayEntity> getGatewaysByOrgIdsForGroupResources(List<String> orgIds) {
        System.out.println("Getting gateways for group resources, orgIds: " + orgIds);
        List<GatewayEntity> allGateways = new ArrayList<>();
        
        for (String orgId : orgIds) {
            try {
                List<GatewayEntity> orgGateways = gatewayRepository.findByOrgId(orgId);
                allGateways.addAll(orgGateways);
            } catch (Exception e) {
                // Log the error but continue with other organizations
                System.err.println("Error getting gateways for org " + orgId + ": " + e.getMessage());
            }
        }
        
        return allGateways;
    }

    /**
     * Get gateways for a specific group, separated by membership status
     * This method returns gateways grouped as "in group" and "not in group"
     */
    public Map<String, List<GatewayEntity>> getGatewaysForGroupByMembership(String groupId) {
        try {
            System.out.println("Getting gateways for group by membership, groupId: " + groupId);
            
            // Get group details
            Optional<GroupsEntity> groupOpt = groupService.getGroupById(groupId);
            if (groupOpt.isEmpty()) {
                throw new RuntimeException("Group not found with id: " + groupId);
            }
            
            GroupsEntity group = groupOpt.get();
            String orgId = group.getOrgId();
            System.out.println("Group found, orgId: " + orgId);
        
        // Get all gateways for the organization
        List<GatewayEntity> allGateways = gatewayRepository.findByOrgId(orgId);
        
        // Get resource sets that this group has access to
        Set<String> groupResourceSetIds = new HashSet<>();
        if (group.getResourceAccesses() != null) {
            groupResourceSetIds = group.getResourceAccesses().stream()
                    .map(ResourceAccess::getResourceSetId)
                    .collect(Collectors.toSet());
        }
        
        // Get all gateway resource sets for this organization
        List<ResourceSetEntity> gatewayResourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(orgId, ResourceType.GATEWAY);
        
        // Find which gateways are in the group's resource sets
        Set<String> gatewaysInGroup = new HashSet<>();
        
        for (ResourceSetEntity resourceSet : gatewayResourceSets) {
            if (groupResourceSetIds.contains(resourceSet.getId())) {
                if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                    // ALL type means all gateways are included
                    allGateways.forEach(gateway -> gatewaysInGroup.add(gateway.getId()));
                } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                    // SELECTED type means only specific gateways are included
                    List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(resourceSet.getId(), ResourceType.GATEWAY);
                    mappings.forEach(mapping -> gatewaysInGroup.add(mapping.getResourceId()));
                }
            }
        }
        
        // Separate gateways by membership status
        List<GatewayEntity> gatewaysInGroupList = allGateways.stream()
                .filter(gateway -> gatewaysInGroup.contains(gateway.getId()))
                .collect(Collectors.toList());
        
        List<GatewayEntity> gatewaysNotInGroupList = allGateways.stream()
                .filter(gateway -> !gatewaysInGroup.contains(gateway.getId()))
                .collect(Collectors.toList());
        
        Map<String, List<GatewayEntity>> result = new HashMap<>();
        result.put("inGroup", gatewaysInGroupList);
        result.put("notInGroup", gatewaysNotInGroupList);
        
        System.out.println("Returning gateways - inGroup: " + gatewaysInGroupList.size() + ", notInGroup: " + gatewaysNotInGroupList.size());
        return result;
        } catch (Exception e) {
            System.err.println("Error in getGatewaysForGroupByMembership: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to get gateways for group by membership: " + e.getMessage());
        }
    }


} 