package com.dsh.auth.controller;


import com.dsh.auth.entity.ResourceSelectionType;
import com.dsh.auth.entity.ResourceSetEntity;
import com.dsh.auth.entity.ResourceType;
import com.dsh.auth.service.ResourceSetMappingService;
import com.dsh.auth.service.ResourceSetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/resource-sets")
public class ResourceSetController {

    @Autowired
    private ResourceSetService resourceSetService;

    @Autowired
    private ResourceSetMappingService resourceSetMappingService;

    /**
     * Create a new resource set
     */
    @PostMapping
    public ResponseEntity<ResourceSetEntity> createResourceSet(@RequestBody ResourceSetEntity resourceSet) {
        try {
            ResourceSetEntity createdResourceSet = resourceSetService.createResourceSet(resourceSet);
            return new ResponseEntity<>(createdResourceSet, HttpStatus.CREATED);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create resource set");
        }
    }

    /**
     * Get all resource sets
     */
    @GetMapping
    public ResponseEntity<List<ResourceSetEntity>> getAllResourceSets() {
        List<ResourceSetEntity> resourceSets = resourceSetService.getAllResourceSets();
        return new ResponseEntity<>(resourceSets, HttpStatus.OK);
    }

    /**
     * List mappings for a resource set
     */
    @GetMapping("/{id}/mappings")
    public ResponseEntity<?> listMappings(@PathVariable String id,
                                          @RequestParam(required = false) ResourceType resourceType) {
        if (resourceType == null) {
            return new ResponseEntity<>(resourceSetMappingService.getMappingsForResourceSet(id), HttpStatus.OK);
        }
        return new ResponseEntity<>(resourceSetMappingService.getMappingsForResourceSet(id, resourceType), HttpStatus.OK);
    }

    /**
     * Add a mapping to a SELECTED resource set
     */
    @PostMapping("/{id}/mappings")
    public ResponseEntity<?> addMapping(@PathVariable String id,
                                        @RequestParam String orgId,
                                        @RequestParam ResourceType resourceType,
                                        @RequestParam String resourceId) {
        return new ResponseEntity<>(resourceSetMappingService.addMapping(orgId, id, resourceType, resourceId), HttpStatus.CREATED);
    }

    /**
     * Remove a single mapping from a resource set
     */
    @DeleteMapping("/{id}/mappings/{resourceId}")
    public ResponseEntity<Void> removeMapping(@PathVariable String id, @PathVariable String resourceId) {
        try {
            System.out.println("Removing mapping for resource set: " + id + ", resource: " + resourceId);
            resourceSetMappingService.removeMapping(id, resourceId);
            System.out.println("Successfully removed mapping for resource set: " + id + ", resource: " + resourceId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Error removing mapping for resource set: " + id + ", resource: " + resourceId + ": " + e.getMessage());
            throw e;
        }
    }

    /**
     * Get resource set by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ResourceSetEntity> getResourceSetById(@PathVariable String id) {
        Optional<ResourceSetEntity> resourceSet = resourceSetService.getResourceSetById(id);
        return resourceSet.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }


    /**
     * Get resource sets by organization ID
     */
    @GetMapping("/org/{orgId}")
    public ResponseEntity<List<ResourceSetEntity>> getResourceSetsByOrgId(@PathVariable String orgId) {
        List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgId(orgId);
        return new ResponseEntity<>(resourceSets, HttpStatus.OK);
    }

    /**
     * Get resource sets by resource type
     */
    @GetMapping("/type/{resourceType}")
    public ResponseEntity<List<ResourceSetEntity>> getResourceSetsByResourceType(@PathVariable ResourceType resourceType) {
        List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByResourceType(resourceType);
        return new ResponseEntity<>(resourceSets, HttpStatus.OK);
    }

    /**
     * Get resource sets by organization ID and resource type
     */
    @GetMapping("/org/{orgId}/type/{resourceType}")
    public ResponseEntity<List<ResourceSetEntity>> getResourceSetsByOrgIdAndResourceType(
            @PathVariable String orgId, @PathVariable ResourceType resourceType) {
        List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceType(orgId, resourceType);
        return new ResponseEntity<>(resourceSets, HttpStatus.OK);
    }

    /**
     * Get resource sets by resource selection type
     */
    @GetMapping("/selection-type/{resourceSelectionType}")
    public ResponseEntity<List<ResourceSetEntity>> getResourceSetsByResourceSelectionType(
            @PathVariable ResourceSelectionType resourceSelectionType) {
        List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByResourceSelectionType(resourceSelectionType);
        return new ResponseEntity<>(resourceSets, HttpStatus.OK);
    }

    /**
     * Get resource sets by organization ID and resource selection type
     */
    @GetMapping("/org/{orgId}/selection-type/{resourceSelectionType}")
    public ResponseEntity<List<ResourceSetEntity>> getResourceSetsByOrgIdAndResourceSelectionType(
            @PathVariable String orgId, @PathVariable ResourceSelectionType resourceSelectionType) {
        List<ResourceSetEntity> resourceSets = resourceSetService.getResourceSetsByOrgIdAndResourceSelectionType(orgId, resourceSelectionType);
        return new ResponseEntity<>(resourceSets, HttpStatus.OK);
    }

    /**
     * Update resource set
     */
    @PutMapping("/{id}")
    public ResponseEntity<ResourceSetEntity> updateResourceSet(@PathVariable String id, 
                                                                               @RequestBody ResourceSetEntity resourceSetDetails) {
        try {
            ResourceSetEntity updatedResourceSet = resourceSetService.updateResourceSet(id, resourceSetDetails);
            return new ResponseEntity<>(updatedResourceSet, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Resource set not found");
        }
    }

    /**
     * Delete resource set
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResourceSet(@PathVariable String id) {
        try {
            resourceSetService.deleteResourceSet(id);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Resource set not found");
        }
    }

    /**
     * Check if resource set exists by name
     */
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> checkResourceSetExists(@PathVariable String name) {
        boolean exists = resourceSetService.existsByName(name);
        return new ResponseEntity<>(exists, HttpStatus.OK);
    }
}
