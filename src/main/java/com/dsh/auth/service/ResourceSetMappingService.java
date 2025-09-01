package com.dsh.auth.service;

import com.dsh.auth.entity.ResourceSelectionType;
import com.dsh.auth.entity.ResourceSetEntity;
import com.dsh.auth.entity.ResourceSetMappingEntity;
import com.dsh.auth.entity.ResourceType;
import com.dsh.auth.repository.ResourceSetEntityRepository;
import com.dsh.auth.repository.ResourceSetMappingEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ResourceSetMappingService {

    @Autowired
    private ResourceSetMappingEntityRepository mappingRepository;

    @Autowired
    private ResourceSetEntityRepository resourceSetRepository;

    public List<ResourceSetMappingEntity> getMappingsForResourceSet(String resourceSetId) {
        return mappingRepository.findByResourceSetId(resourceSetId);
    }

    public List<ResourceSetMappingEntity> getMappingsForResourceSet(String resourceSetId, ResourceType resourceType) {
        return mappingRepository.findByResourceSetIdAndResourceType(resourceSetId, resourceType);
    }

    public ResourceSetMappingEntity addMapping(String orgId, String resourceSetId, ResourceType resourceType, String resourceId) {
        ResourceSetEntity resourceSet = resourceSetRepository.findById(resourceSetId)
                .orElseThrow(() -> new IllegalArgumentException("Resource set not found: " + resourceSetId));

        if (resourceSet.getResourceSelectionType() == ResourceSelectionType.ALL) {
            throw new IllegalStateException("Mappings are not allowed when selection type is ALL");
        }

        if (resourceSet.getResourceType() != resourceType) {
            throw new IllegalArgumentException("Resource type mismatch for resource set");
        }

        if (mappingRepository.existsByResourceSetIdAndResourceId(resourceSetId, resourceId)) {
            // idempotent behavior
            return mappingRepository.findByResourceSetId(resourceSetId).stream()
                    .filter(m -> m.getResourceId().equals(resourceId))
                    .findFirst()
                    .orElse(null);
        }

        ResourceSetMappingEntity mapping = ResourceSetMappingEntity.builder()
                .orgId(orgId)
                .resourceSetId(resourceSetId)
                .resourceType(resourceType)
                .resourceId(resourceId)
                .build();
        return mappingRepository.save(mapping);
    }

    public void removeMapping(String resourceSetId, String resourceId) {
        System.out.println("ResourceSetMappingService.removeMapping called with resourceSetId: " + resourceSetId + ", resourceId: " + resourceId);
        
        List<ResourceSetMappingEntity> mappings = mappingRepository.findByResourceSetId(resourceSetId);
        System.out.println("Found " + mappings.size() + " mappings for resource set: " + resourceSetId);
        
        mappings.stream()
                .filter(m -> m.getResourceId().equals(resourceId))
                .findFirst()
                .ifPresent(m -> {
                    System.out.println("Deleting mapping with ID: " + m.getId() + " for resource: " + resourceId);
                    mappingRepository.deleteById(m.getId());
                    System.out.println("Successfully deleted mapping with ID: " + m.getId());
                });
        
        System.out.println("removeMapping completed for resourceSetId: " + resourceSetId + ", resourceId: " + resourceId);
    }

    public void removeAllForResourceSet(String resourceSetId) {
        mappingRepository.deleteByResourceSetId(resourceSetId);
    }
}


