package com.dsh.auth.service;

import com.dsh.auth.entity.ResourceSetEntity;
import com.dsh.auth.entity.ResourceSelectionType;
import com.dsh.auth.entity.ResourceType;
import com.dsh.auth.repository.ResourceSetEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ResourceSetService {

    @Autowired
    private ResourceSetEntityRepository resourceSetRepository;

    @Autowired
    private ResourceSetMappingService resourceSetMappingService;

    /**
     * Create a new resource set
     */
    public ResourceSetEntity createResourceSet(ResourceSetEntity resourceSet) {
        // For SELECTED resource sets, resource IDs should be added via separate mapping calls
        // after the resource set is created
        ResourceSetEntity saved = resourceSetRepository.save(ResourceSetEntity.builder()
                .id(resourceSet.getId())
                .name(resourceSet.getName())
                .orgId(resourceSet.getOrgId())
                .resourceSelectionType(resourceSet.getResourceSelectionType())
                .resourceType(resourceSet.getResourceType())
                .build());

        return saved;
    }

    /**
     * Get all resource sets
     */
    public List<ResourceSetEntity> getAllResourceSets() {
        return resourceSetRepository.findAll();
    }

    /**
     * Get resource set by ID
     */
    public Optional<ResourceSetEntity> getResourceSetById(String id) {
        return resourceSetRepository.findById(id);
    }

    /**
     * Get resource sets by organization ID
     */
    public List<ResourceSetEntity> getResourceSetsByOrgId(String orgId) {
        return resourceSetRepository.findByOrgId(orgId);
    }

    /**
     * Get resource sets by resource type
     */
    public List<ResourceSetEntity> getResourceSetsByResourceType(ResourceType resourceType) {
        return resourceSetRepository.findByResourceType(resourceType);
    }

    /**
     * Get resource sets by organization ID and resource type
     */
    public List<ResourceSetEntity> getResourceSetsByOrgIdAndResourceType(String orgId, ResourceType resourceType) {
        return resourceSetRepository.findByOrgIdAndResourceType(orgId, resourceType);
    }

    /**
     * Get resource sets by resource selection type
     */
    public List<ResourceSetEntity> getResourceSetsByResourceSelectionType(ResourceSelectionType resourceSelectionType) {
        return resourceSetRepository.findByResourceSelectionType(resourceSelectionType);
    }

    /**
     * Get resource sets by organization ID and resource selection type
     */
    public List<ResourceSetEntity> getResourceSetsByOrgIdAndResourceSelectionType(String orgId, ResourceSelectionType resourceSelectionType) {
        return resourceSetRepository.findByOrgIdAndResourceSelectionType(orgId, resourceSelectionType);
    }

    /**
     * Update resource set
     */
    public ResourceSetEntity updateResourceSet(String id, ResourceSetEntity resourceSetDetails) {
        Optional<ResourceSetEntity> existingResourceSet = resourceSetRepository.findById(id);
        if (existingResourceSet.isPresent()) {
            ResourceSetEntity resourceSet = existingResourceSet.get();
            resourceSet.setName(resourceSetDetails.getName());
            resourceSet.setOrgId(resourceSetDetails.getOrgId());
            ResourceSelectionType oldSel = resourceSet.getResourceSelectionType();
            ResourceSelectionType newSel = resourceSetDetails.getResourceSelectionType();
            ResourceType oldType = resourceSet.getResourceType();
            ResourceType newType = resourceSetDetails.getResourceType();

            // If switching to ALL, ensure no mappings remain
            if (newSel == ResourceSelectionType.ALL) {
                resourceSetMappingService.removeAllForResourceSet(id);
            }

            // If switching to SELECTED from ALL, mappings should be added via separate calls
            if (oldSel == ResourceSelectionType.ALL && newSel == ResourceSelectionType.SELECTED) {
                // Mappings will be added via separate API calls after the resource set is updated
            }

            // If resource type changed while SELECTED, drop old mappings
            if (oldType != newType && newSel == ResourceSelectionType.SELECTED) {
                resourceSetMappingService.removeAllForResourceSet(id);
                // New mappings should be added via separate API calls
            }

            resourceSet.setResourceSelectionType(newSel);
            resourceSet.setResourceType(newType);
            return resourceSetRepository.save(resourceSet);
        }
        throw new RuntimeException("Resource set not found with id: " + id);
    }

    /**
     * Delete resource set
     */
    public void deleteResourceSet(String id) {
        if (resourceSetRepository.existsById(id)) {
            // Cascade delete mappings
            resourceSetMappingService.removeAllForResourceSet(id);
            resourceSetRepository.deleteById(id);
        } else {
            throw new RuntimeException("Resource set not found with id: " + id);
        }
    }

    public void deleteResourceSetsByOrgId(String orgId) {
        List<ResourceSetEntity> resourceSets = resourceSetRepository.findByOrgId(orgId);
        if (!resourceSets.isEmpty()) {
            resourceSetRepository.deleteAll(resourceSets);
        }
    }

    /**
     * Check if resource set exists by name
     */
    public boolean existsByName(String name) {
        return resourceSetRepository.existsByName(name);
    }

    /**
     * Create resource set if it doesn't exist
     */
    public ResourceSetEntity createResourceSet(String name, String orgId,
                                                        ResourceSelectionType resourceSelectionType, 
                                                        ResourceType resourceType) {

        ResourceSetEntity newResourceSet = ResourceSetEntity.builder()
                .name(name)
                .orgId(orgId)
                .resourceSelectionType(resourceSelectionType)
                .resourceType(resourceType)
                .build();
        
        return createResourceSet(newResourceSet);
    }

    /**
     * Add resource to resource set
     */
    public ResourceSetEntity addResourceToResourceSet(String resourceSetId, String resourceId) {
        ResourceSetEntity resourceSet = resourceSetRepository.findById(resourceSetId)
                .orElseThrow(() -> new RuntimeException("Resource set not found with id: " + resourceSetId));
        resourceSetMappingService.addMapping(resourceSet.getOrgId(), resourceSetId, resourceSet.getResourceType(), resourceId);
        return resourceSet; // entity metadata unchanged; mappings stored separately
    }

    /**
     * Remove resource from resource set
     */
    public ResourceSetEntity removeResourceFromResourceSet(String resourceSetId, String resourceId) {
        ResourceSetEntity resourceSet = resourceSetRepository.findById(resourceSetId)
                .orElseThrow(() -> new RuntimeException("Resource set not found with id: " + resourceSetId));
        resourceSetMappingService.removeMapping(resourceSetId, resourceId);
        return resourceSet;
    }

    /**
     * Find and delete all resource sets associated with a specific group
     */
    public void deleteResourceSetsByGroupId(String groupId) {
        // Find resource sets that contain the group ID in their name
        List<ResourceSetEntity> groupResourceSets = resourceSetRepository.findByNameContaining("GROUP-" + groupId);
        
        // Delete each resource set (this will cascade delete mappings)
        for (ResourceSetEntity resourceSet : groupResourceSets) {
            deleteResourceSet(resourceSet.getId());
        }
    }
}
