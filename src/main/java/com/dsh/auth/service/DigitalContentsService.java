package com.dsh.auth.service;

import com.dsh.auth.entity.*;
import com.dsh.auth.repository.DigitalContentsEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DigitalContentsService {

    @Autowired
    private DigitalContentsEntityRepository digitalContentsEntityRepository;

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
     * Create a new digital content
     */
    public ContentsEntity createDigitalContent(ContentsEntity digitalContent, String userId) {
        // Check if user has permission to create digital contents in org resource set with ALL selection type
        if (!permissionCheckService.hasPermissionForResourceSetWithAllSelectionType(userId, digitalContent.getOrgId(), ResourceType.DIGITAL_CONTENT, PermissionLevel.WRITE)) {
            throw new RuntimeException("User does not have permission to create digital contents");
        }

        // Check if digital content with same name already exists in the org
        if (digitalContentsEntityRepository.existsByName(digitalContent.getName())) {
            throw new RuntimeException("Digital content with name '" + digitalContent.getName() + "' already exists");
        }

        // Save the digital content
        ContentsEntity savedDigitalContent = digitalContentsEntityRepository.save(digitalContent);

        // Handle visibility-based resource set management
        handleContentVisibility(savedDigitalContent);

        return savedDigitalContent;
    }

    /**
     * Get all digital contents for an organization
     */
    public List<ContentsEntity> getDigitalContentsByOrgId(String orgId, String userId) {
        return getDigitalContentsByOrgIdWithResourceSetFilter(orgId, userId);
    }

    /**
     * Get all digital contents for multiple organizations that the user has access to
     * This method filters contents based on the resource sets the user's groups have access to
     */
    public List<ContentsEntity> getDigitalContentsByOrgIds(List<String> orgIds, String userId) {
        List<ContentsEntity> allContents = new ArrayList<>();
        
        for (String orgId : orgIds) {
            try {
                // Get user's accessible contents for this organization based on resource sets
                List<ContentsEntity> orgContents = getDigitalContentsByOrgIdWithResourceSetFilter(orgId, userId);
                allContents.addAll(orgContents);
            } catch (Exception e) {
                // Log the error but continue with other organizations
                System.err.println("Error getting contents for org " + orgId + ": " + e.getMessage());
            }
        }
        
        return allContents;
    }

    /**
     * Get digital contents for an organization filtered by user's resource set access
     * This method ensures users only see contents they have access to based on their group's resource sets
     * and special admin privileges (portal super admin, portal admin, org admin)
     */
    private List<ContentsEntity> getDigitalContentsByOrgIdWithResourceSetFilter(String orgId, String userId) {
        // Check for special admin scenarios first - portal super admin and portal admin can see all contents
        if (permissionCheckService.hasSpecialAdminAccess(userId, orgId, ResourceType.DIGITAL_CONTENT, PermissionLevel.READ)) {
            // Admin users get access to all contents in the organization
            return digitalContentsEntityRepository.findByOrgId(orgId);
        }
        
        // Get user's groups in this organization
        List<GroupsEntity> userGroups = userGroupService.getUserGroupsByOrgId(userId, orgId);
        
        if (userGroups.isEmpty()) {
            // User has no groups in this organization, so no access
            return new ArrayList<>();
        }
        
        // Collect all content IDs that the user has access to through their groups
        Set<String> accessibleContentIds = new HashSet<>();
        
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if this is a digital content resource set
                        if (resourceSet.getResourceType() == ResourceType.DIGITAL_CONTENT) {
                            if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                                // ALL selection type means access to all contents in the organization
                                List<ContentsEntity> allContents = digitalContentsEntityRepository.findByOrgId(orgId);
                                allContents.forEach(content -> accessibleContentIds.add(content.getId()));
                            } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                                // SELECTED selection type means access only to specific contents
                                List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(resourceSet.getId(), ResourceType.DIGITAL_CONTENT);
                                mappings.forEach(mapping -> accessibleContentIds.add(mapping.getResourceId()));
                            }
                        }
                    }
                }
            }
        }
        
        // If user has no accessible content IDs, return empty list
        if (accessibleContentIds.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Get all contents and filter by accessible IDs
        List<ContentsEntity> allContents = digitalContentsEntityRepository.findByOrgId(orgId);
        return allContents.stream()
                .filter(content -> accessibleContentIds.contains(content.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Get digital content by ID
     */
    public Optional<ContentsEntity> getDigitalContentById(String id, String userId) {
        Optional<ContentsEntity> digitalContent = digitalContentsEntityRepository.findById(id);
        if (digitalContent.isPresent()) {
            String orgId = digitalContent.get().getOrgId();
            // Check if user has permission to read digital contents in this organization
            if (!permissionCheckService.hasPermission(userId, orgId, digitalContent.get().getId(), ResourceType.DIGITAL_CONTENT, PermissionLevel.READ)) {
                throw new RuntimeException("User does not have permission to read digital contents");
            }
        }
        return digitalContent;
    }

    /**
     * Update digital content
     */
    public ContentsEntity updateDigitalContent(String id, ContentsEntity digitalContentDetails, String userId) {
        Optional<ContentsEntity> existingDigitalContent = digitalContentsEntityRepository.findById(id);
        if (existingDigitalContent.isPresent()) {
            ContentsEntity digitalContent = existingDigitalContent.get();
            String orgId = digitalContent.getOrgId();
            
            // Check if user has permission to update digital contents in this organization
            if (!permissionCheckService.hasPermission(userId, orgId, existingDigitalContent.get().getId(), ResourceType.DIGITAL_CONTENT, PermissionLevel.WRITE)) {
                throw new RuntimeException("User does not have permission to update digital contents");
            }

            // Store the old visibility for comparison
            String oldVisibility = digitalContent.getVisibility();
            
            // Update fields
            digitalContent.setName(digitalContentDetails.getName());
            digitalContent.setDescription(digitalContentDetails.getDescription());
            digitalContent.setVisibility(digitalContentDetails.getVisibility());

            // Save the updated content
            ContentsEntity savedContent = digitalContentsEntityRepository.save(digitalContent);
            
            // Handle visibility changes
            handleContentVisibilityChange(savedContent, oldVisibility);

            return savedContent;
        }
        throw new RuntimeException("Digital content not found with id: " + id);
    }

    /**
     * Delete digital content
     */
    public void deleteDigitalContent(String id, String userId) {
        Optional<ContentsEntity> digitalContent = digitalContentsEntityRepository.findById(id);
        if (digitalContent.isPresent()) {
            String orgId = digitalContent.get().getOrgId();
            
            // Check if user has permission to delete digital contents in this organization
            if (!permissionCheckService.hasPermission(userId, orgId, digitalContent.get().getId(), ResourceType.DIGITAL_CONTENT, PermissionLevel.DELETE)) {
                throw new RuntimeException("User does not have permission to delete digital contents");
            }

            // Remove digital content from resource set
            removeDigitalContentFromResourceSet(digitalContent.get());

            // Delete the digital content
            digitalContentsEntityRepository.deleteById(id);
        } else {
            throw new RuntimeException("Digital content not found with id: " + id);
        }
    }

    /**
     * Search digital contents by name with resource set filtering
     */
    public List<ContentsEntity> searchDigitalContentsByName(String orgId, String name, String userId) {
        // Check for special admin scenarios first - portal super admin and portal admin can see all contents
        if (permissionCheckService.hasSpecialAdminAccess(userId, orgId, ResourceType.DIGITAL_CONTENT, PermissionLevel.READ)) {
            // Admin users get access to all contents in the organization
            return digitalContentsEntityRepository.findByOrgIdAndNameContainingIgnoreCase(orgId, name);
        }
        
        // Get user's groups in this organization
        List<GroupsEntity> userGroups = userGroupService.getUserGroupsByOrgId(userId, orgId);
        
        if (userGroups.isEmpty()) {
            // User has no groups in this organization, so no access
            return new ArrayList<>();
        }
        
        // Collect all content IDs that the user has access to through their groups
        Set<String> accessibleContentIds = new HashSet<>();
        
        for (GroupsEntity group : userGroups) {
            if (group.getResourceAccesses() != null) {
                for (ResourceAccess resourceAccess : group.getResourceAccesses()) {
                    // Get the resource set
                    Optional<ResourceSetEntity> resourceSetOpt = resourceSetService.getResourceSetById(resourceAccess.getResourceSetId());
                    if (resourceSetOpt.isPresent()) {
                        ResourceSetEntity resourceSet = resourceSetOpt.get();
                        
                        // Check if this is a digital content resource set
                        if (resourceSet.getResourceType() == ResourceType.DIGITAL_CONTENT) {
                            if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                                // ALL selection type means access to all contents in the organization
                                // For search, we'll get all contents and filter by name later
                                List<ContentsEntity> allContents = digitalContentsEntityRepository.findByOrgId(orgId);
                                allContents.forEach(content -> accessibleContentIds.add(content.getId()));
                            } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                                // SELECTED selection type means access only to specific contents
                                List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(resourceSet.getId(), ResourceType.DIGITAL_CONTENT);
                                mappings.forEach(mapping -> accessibleContentIds.add(mapping.getResourceId()));
                            }
                        }
                    }
                }
            }
        }
        
        // If user has no accessible content IDs, return empty list
        if (accessibleContentIds.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Get all contents that match the name search and filter by accessible IDs
        List<ContentsEntity> matchingContents = digitalContentsEntityRepository.findByOrgIdAndNameContainingIgnoreCase(orgId, name);
        return matchingContents.stream()
                .filter(content -> accessibleContentIds.contains(content.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Delete all digital contents for an organization (used for cascading delete)
     */
    public void deleteDigitalContentsByOrgId(String orgId) {
        List<ContentsEntity> digitalContents = digitalContentsEntityRepository.findByOrgId(orgId);
        
        for (ContentsEntity digitalContent : digitalContents) {
            try {
                // Remove digital content from resource set
                removeDigitalContentFromResourceSet(digitalContent);
                // Delete the digital content
                digitalContentsEntityRepository.deleteById(digitalContent.getId());
            } catch (Exception e) {
                // Log the error but continue with other digital contents
                System.err.println("Failed to delete digital content " + digitalContent.getId() + ": " + e.getMessage());
            }
        }
    }

    /**
     * Add digital content to the corresponding resource set
     */
    private void addDigitalContentToResourceSet(ContentsEntity digitalContent) {
        try {
            // Find the resource set for this organization
            List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(
                    digitalContent.getOrgId(), ResourceType.DIGITAL_CONTENT);

            for (ResourceSetEntity resourceSet : resourceSets) {
                if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                    resourceSetService.addResourceToResourceSet(resourceSet.getId(), digitalContent.getId());
                }
            }
        } catch (Exception e) {
            // Log the error but don't fail the digital content creation
            System.err.println("Failed to add  digital content to resource set: " + e.getMessage());
        }
    }

    /**
     * Remove digital content from the corresponding resource set
     */
    private void removeDigitalContentFromResourceSet(ContentsEntity digitalContent) {
        try {
            // Find the resource set for this organization
            List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(
                    digitalContent.getOrgId(), ResourceType.DIGITAL_CONTENT);

            for (ResourceSetEntity resourceSet : resourceSets) {
                if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                    resourceSetService.removeResourceFromResourceSet(resourceSet.getId(), digitalContent.getId());
                }
            }
        } catch (Exception e) {
            // Log the error but don't fail the digital content deletion
            System.err.println("Failed to remove digital content from resource set: " + e.getMessage());
        }
    }

    // ===== GROUP RESOURCE MANAGEMENT METHODS (No User Permissions Required) =====

    /**
     * Get all digital contents for an organization (for group resource management)
     * This method is used for group resource management and doesn't require user permissions
     */
    public List<ContentsEntity> getDigitalContentsByOrgIdForGroupResources(String orgId) {
        System.out.println("Getting contents for group resources, orgId: " + orgId);
        return digitalContentsEntityRepository.findByOrgId(orgId);
    }

    /**
     * Get all digital contents for multiple organizations (for group resource management)
     * This method is used for group resource management and doesn't require user permissions
     */
    public List<ContentsEntity> getDigitalContentsByOrgIdsForGroupResources(List<String> orgIds) {
        System.out.println("Getting contents for group resources, orgIds: " + orgIds);
        List<ContentsEntity> allContents = new ArrayList<>();
        
        for (String orgId : orgIds) {
            try {
                List<ContentsEntity> orgContents = digitalContentsEntityRepository.findByOrgId(orgId);
                allContents.addAll(orgContents);
            } catch (Exception e) {
                // Log the error but continue with other organizations
                System.err.println("Error getting contents for org " + orgId + ": " + e.getMessage());
            }
        }
        
        return allContents;
    }

    /**
     * Get contents for a specific group, separated by membership status
     * This method returns contents grouped as "in group" and "not in group"
     */
    public Map<String, List<ContentsEntity>> getContentsForGroupByMembership(String groupId) {
        try {
            System.out.println("Getting contents for group by membership, groupId: " + groupId);
            
            // Get group details
            Optional<GroupsEntity> groupOpt = groupService.getGroupById(groupId);
            if (groupOpt.isEmpty()) {
                throw new RuntimeException("Group not found with id: " + groupId);
            }
            
            GroupsEntity group = groupOpt.get();
            String orgId = group.getOrgId();
            System.out.println("Group found, orgId: " + orgId);
        
        // Get all contents for the organization
        List<ContentsEntity> allContents = digitalContentsEntityRepository.findByOrgId(orgId);
        
        // Get resource sets that this group has access to
        Set<String> groupResourceSetIds = new HashSet<>();
        if (group.getResourceAccesses() != null) {
            groupResourceSetIds = group.getResourceAccesses().stream()
                    .map(ResourceAccess::getResourceSetId)
                    .collect(Collectors.toSet());
        }
        
        // Get all content resource sets for this organization
        List<ResourceSetEntity> contentResourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(orgId, ResourceType.DIGITAL_CONTENT);
        
        // Find which contents are in the group's resource sets
        Set<String> contentsInGroup = new HashSet<>();
        
        for (ResourceSetEntity resourceSet : contentResourceSets) {
            if (groupResourceSetIds.contains(resourceSet.getId())) {
                if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
                    // ALL type means all contents are included
                    allContents.forEach(content -> contentsInGroup.add(content.getId()));
                } else if (resourceSet.getResourceSelectionType() == ResourceSelectionType.SELECTED) {
                    // SELECTED type means only specific contents are included
                    List<ResourceSetMappingEntity> mappings = resourceSetMappingService.getMappingsForResourceSet(resourceSet.getId(), ResourceType.DIGITAL_CONTENT);
                    mappings.forEach(mapping -> contentsInGroup.add(mapping.getResourceId()));
                }
            }
        }
        
        // Separate contents by membership status
        List<ContentsEntity> contentsInGroupList = allContents.stream()
                .filter(content -> contentsInGroup.contains(content.getId()))
                .collect(Collectors.toList());
        
        List<ContentsEntity> contentsNotInGroupList = allContents.stream()
                .filter(content -> !contentsInGroup.contains(content.getId()))
                .collect(Collectors.toList());
        
        Map<String, List<ContentsEntity>> result = new HashMap<>();
        result.put("inGroup", contentsInGroupList);
        result.put("notInGroup", contentsNotInGroupList);
        
        System.out.println("Returning contents - inGroup: " + contentsInGroupList.size() + ", notInGroup: " + contentsNotInGroupList.size());
        return result;
        } catch (Exception e) {
            System.err.println("Error in getContentsForGroupByMembership: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to get contents for group by membership: " + e.getMessage());
        }
    }

    /**
     * Handle content visibility for new contents
     */
    private void handleContentVisibility(ContentsEntity content) {
        // Treat null visibility as INTERNAL for backward compatibility
        String visibility = (content.getVisibility() == null) ? "INTERNAL" : content.getVisibility();
        
        if ("EXTERNAL".equals(visibility)) {
            addContentToExternalResourceSet(content);
        }
        // For INTERNAL visibility, no action needed as it will be part of ALL resource sets
    }

    /**
     * Handle content visibility changes for existing contents
     */
    private void handleContentVisibilityChange(ContentsEntity content, String oldVisibility) {
        // Treat null visibility as INTERNAL for backward compatibility
        String normalizedOldVisibility = (oldVisibility == null) ? "INTERNAL" : oldVisibility;
        
        if ("EXTERNAL".equals(normalizedOldVisibility) && "INTERNAL".equals(content.getVisibility())) {
            // Changed from EXTERNAL to INTERNAL - remove from external resource set
            removeContentFromExternalResourceSet(content);
        } else if ("INTERNAL".equals(normalizedOldVisibility) && "EXTERNAL".equals(content.getVisibility())) {
            // Changed from INTERNAL to EXTERNAL - add to external resource set
            addContentToExternalResourceSet(content);
        }
        // If visibility didn't change, no action needed
    }

    /**
     * Add content to the EXTERNAL-USER-RESOURCE-SET for the organization
     */
    private void addContentToExternalResourceSet(ContentsEntity content) {
        try {
            // Find the EXTERNAL-USER-RESOURCE-SET for contents in this organization
            List<ResourceSetEntity> externalResourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(content.getOrgId(), ResourceType.DIGITAL_CONTENT);
            ResourceSetEntity externalResourceSet = externalResourceSets.stream()
                    .filter(rs -> "EXTERNAL-USER-RESOURCE-SET".equals(rs.getName()))
                    .findFirst()
                    .orElse(null);

            if (externalResourceSet != null) {
                // Add the content to the external resource set
                resourceSetMappingService.addMapping(content.getOrgId(), externalResourceSet.getId(), ResourceType.DIGITAL_CONTENT, content.getId());
                System.out.println("Added content " + content.getName() + " to EXTERNAL-USER-RESOURCE-SET");
            } else {
                System.out.println("EXTERNAL-USER-RESOURCE-SET not found for organization: " + content.getOrgId());
            }
        } catch (Exception e) {
            System.err.println("Error adding content to external resource set: " + e.getMessage());
        }
    }

    /**
     * Remove content from the EXTERNAL-USER-RESOURCE-SET for the organization
     */
    private void removeContentFromExternalResourceSet(ContentsEntity content) {
        try {
            // Find the EXTERNAL-USER-RESOURCE-SET for contents in this organization
            List<ResourceSetEntity> externalResourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(content.getOrgId(), ResourceType.DIGITAL_CONTENT);
            ResourceSetEntity externalResourceSet = externalResourceSets.stream()
                    .filter(rs -> "EXTERNAL-USER-RESOURCE-SET".equals(rs.getName()))
                    .findFirst()
                    .orElse(null);

            if (externalResourceSet != null) {
                // Remove the content from the external resource set
                resourceSetMappingService.removeMapping(externalResourceSet.getId(), content.getId());
                System.out.println("Removed content " + content.getName() + " from EXTERNAL-USER-RESOURCE-SET");
            } else {
                System.out.println("EXTERNAL-USER-RESOURCE-SET not found for organization: " + content.getOrgId());
            }
        } catch (Exception e) {
            System.err.println("Error removing content from external resource set: " + e.getMessage());
        }
    }
} 