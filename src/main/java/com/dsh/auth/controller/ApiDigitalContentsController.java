package com.dsh.auth.controller;

import com.dsh.auth.entity.ContentsEntity;
import com.dsh.auth.service.DigitalContentsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/contents")
public class ApiDigitalContentsController {

    @Autowired
    private DigitalContentsService digitalContentsService;

    /**
     * Create a new API digital content
     */
    @PostMapping
    public ResponseEntity<?> createApiDigitalContent(
            @RequestBody ContentsEntity apiDigitalContent,
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Org-ID") String orgId) {
        try {
            // Set the organization ID from the header
            apiDigitalContent.setOrgId(orgId);
            ContentsEntity createdApiDigitalContent = digitalContentsService.createDigitalContent(apiDigitalContent, userId);
            return new ResponseEntity<>(createdApiDigitalContent, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            // Return 403 Forbidden for permission errors, 400 for other validation errors
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to create API digital content"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get all API digital contents for an organization
     */
    @GetMapping("/org/{orgId}")
    public ResponseEntity<?> getApiDigitalContentsByOrgId(
            @PathVariable String orgId,
            @RequestHeader("X-User-ID") String userId) {
        try {
            List<ContentsEntity> apiDigitalContents = digitalContentsService.getDigitalContentsByOrgId(orgId, userId);
            return new ResponseEntity<>(apiDigitalContents, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to retrieve API digital contents"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get all API digital contents for multiple organizations that the user has access to
     */
    @GetMapping("/orgs")
    public ResponseEntity<?> getApiDigitalContentsByOrgIds(
            @RequestParam List<String> orgIds,
            @RequestHeader("X-User-ID") String userId) {
        try {
            List<ContentsEntity> apiDigitalContents = digitalContentsService.getDigitalContentsByOrgIds(orgIds, userId);
            return new ResponseEntity<>(apiDigitalContents, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to retrieve API digital contents"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get API digital content by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getApiDigitalContentById(
            @PathVariable String id,
            @RequestHeader("X-User-ID") String userId) {
        try {
            Optional<ContentsEntity> apiDigitalContent = digitalContentsService.getDigitalContentById(id, userId);
            return apiDigitalContent.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to retrieve API digital content"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update API digital content
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateApiDigitalContent(
            @PathVariable String id,
            @RequestBody ContentsEntity apiDigitalContentDetails,
            @RequestHeader("X-User-ID") String userId) {
        try {
            ContentsEntity updatedApiDigitalContent = digitalContentsService.updateDigitalContent(id, apiDigitalContentDetails, userId);
            return new ResponseEntity<>(updatedApiDigitalContent, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(Map.of("error", "API digital content not found"), HttpStatus.NOT_FOUND);
            } else if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to update API digital content"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete API digital content
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteApiDigitalContent(
            @PathVariable String id,
            @RequestHeader("X-User-ID") String userId) {
        try {
            digitalContentsService.deleteDigitalContent(id, userId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(Map.of("error", "API digital content not found"), HttpStatus.NOT_FOUND);
            } else if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to delete API digital content"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Search API digital contents by name
     */
    @GetMapping("/org/{orgId}/search")
    public ResponseEntity<?> searchApiDigitalContentsByName(
            @PathVariable String orgId,
            @RequestParam String name,
            @RequestHeader("X-User-ID") String userId) {
        try {
            List<ContentsEntity> apiDigitalContents = digitalContentsService.searchDigitalContentsByName(orgId, name, userId);
            return new ResponseEntity<>(apiDigitalContents, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to search API digital contents"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ===== GROUP RESOURCE MANAGEMENT ENDPOINTS (No User ID Required) =====

    /**
     * Get all API digital contents for an organization (for group resource management)
     * This endpoint is used for group resource management and doesn't require user context
     */
    @GetMapping("/group-resources/org/{orgId}")
    public ResponseEntity<List<ContentsEntity>> getContentsForGroupResources(@PathVariable String orgId) {
        try {
            System.out.println("Fetching contents for group resources, orgId: " + orgId);
            List<ContentsEntity> contents = digitalContentsService.getDigitalContentsByOrgIdForGroupResources(orgId);
            return new ResponseEntity<>(contents, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve contents for group resources");
        }
    }

    /**
     * Get all API digital contents for multiple organizations (for group resource management)
     * This endpoint is used for group resource management and doesn't require user context
     */
    @GetMapping("/group-resources/orgs")
    public ResponseEntity<List<ContentsEntity>> getContentsForGroupResourcesByOrgIds(
            @RequestParam List<String> orgIds) {
        try {
            System.out.println("Fetching contents for group resources, org IDs: " + orgIds);
            List<ContentsEntity> contents = digitalContentsService.getDigitalContentsByOrgIdsForGroupResources(orgIds);
            return new ResponseEntity<>(contents, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve contents for group resources");
        }
    }

    /**
     * Get contents for a specific group, separated by membership status
     * This endpoint returns contents grouped as "in group" and "not in group"
     */
    @GetMapping("/group-resources/group/{groupId}")
    public ResponseEntity<Map<String, List<ContentsEntity>>> getContentsForGroupByMembership(@PathVariable String groupId) {
        try {
            System.out.println("Fetching contents for group by membership, groupId: " + groupId);
            Map<String, List<ContentsEntity>> result = digitalContentsService.getContentsForGroupByMembership(groupId);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve contents for group by membership");
        }
    }
}
