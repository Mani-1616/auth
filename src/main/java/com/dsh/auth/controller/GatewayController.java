package com.dsh.auth.controller;

import com.dsh.auth.entity.GatewayEntity;
import com.dsh.auth.service.GatewayService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/gateways")
public class GatewayController {

    @Autowired
    private GatewayService gatewayService;

    /**
     * Create a new gateway
     */
    @PostMapping
    public ResponseEntity<?> createGateway(
            @RequestBody GatewayEntity gateway,
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Org-ID") String orgId) {
        try {
            // Set the organization ID from the header
            gateway.setOrgId(orgId);
            GatewayEntity createdGateway = gatewayService.createGateway(gateway, userId);
            return new ResponseEntity<>(createdGateway, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            // Return 403 Forbidden for permission errors, 400 for other validation errors
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to create gateway"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get all gateways for an organization
     */
    @GetMapping("/org/{orgId}")
    public ResponseEntity<?> getGatewaysByOrgId(
            @PathVariable String orgId,
            @RequestHeader("X-User-ID") String userId) {
        try {
            System.out.println("Fetching gateways for orgId: " + orgId + " and userId: " + userId);
            List<GatewayEntity> gateways = gatewayService.getGatewaysByOrgId(orgId, userId);
            return new ResponseEntity<>(gateways, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to retrieve gateways"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get all gateways for multiple organizations that the user has access to
     */
    @GetMapping("/orgs")
    public ResponseEntity<?> getGatewaysByOrgIds(
            @RequestParam List<String> orgIds,
            @RequestHeader("X-User-ID") String userId) {
        try {
            System.out.println("Fetching gateways for org IDs: " + orgIds + " and user ID: " + userId);
            List<GatewayEntity> gateways = gatewayService.getGatewaysByOrgIds(orgIds, userId);
            return new ResponseEntity<>(gateways, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to retrieve gateways"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get gateway by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getGatewayById(
            @PathVariable String id,
            @RequestHeader("X-User-ID") String userId) {
        try {
            Optional<GatewayEntity> gateway = gatewayService.getGatewayById(id, userId);
            return gateway.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                    .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to retrieve gateway"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update gateway
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateGateway(
            @PathVariable String id,
            @RequestBody GatewayEntity gatewayDetails,
            @RequestHeader("X-User-ID") String userId) {
        try {
            GatewayEntity updatedGateway = gatewayService.updateGateway(id, gatewayDetails, userId);
            return new ResponseEntity<>(updatedGateway, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(Map.of("error", "Gateway not found"), HttpStatus.NOT_FOUND);
            } else if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to update gateway"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete gateway
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGateway(
            @PathVariable String id,
            @RequestHeader("X-User-ID") String userId) {
        try {
            gatewayService.deleteGateway(id, userId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(Map.of("error", "Gateway not found"), HttpStatus.NOT_FOUND);
            } else if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to delete gateway"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Search gateways by name
     */
    @GetMapping("/org/{orgId}/search")
    public ResponseEntity<?> searchGatewaysByName(
            @PathVariable String orgId,
            @RequestParam String name,
            @RequestHeader("X-User-ID") String userId) {
        try {
            List<GatewayEntity> gateways = gatewayService.searchGatewaysByName(orgId, name, userId);
            return new ResponseEntity<>(gateways, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.FORBIDDEN);
            } else {
                return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            return new ResponseEntity<>(Map.of("error", "Failed to search gateways"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ===== GROUP RESOURCE MANAGEMENT ENDPOINTS (No User ID Required) =====

    /**
     * Get all gateways for an organization (for group resource management)
     * This endpoint is used for group resource management and doesn't require user context
     */
    @GetMapping("/group-resources/org/{orgId}")
    public ResponseEntity<List<GatewayEntity>> getGatewaysForGroupResources(@PathVariable String orgId) {
        try {
            System.out.println("Fetching gateways for group resources, orgId: " + orgId);
            List<GatewayEntity> gateways = gatewayService.getGatewaysByOrgIdForGroupResources(orgId);
            return new ResponseEntity<>(gateways, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve gateways for group resources");
        }
    }

    /**
     * Get all gateways for multiple organizations (for group resource management)
     * This endpoint is used for group resource management and doesn't require user context
     */
    @GetMapping("/group-resources/orgs")
    public ResponseEntity<List<GatewayEntity>> getGatewaysForGroupResourcesByOrgIds(
            @RequestParam List<String> orgIds) {
        try {
            System.out.println("Fetching gateways for group resources, org IDs: " + orgIds);
            List<GatewayEntity> gateways = gatewayService.getGatewaysByOrgIdsForGroupResources(orgIds);
            return new ResponseEntity<>(gateways, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve gateways for group resources");
        }
    }

    /**
     * Get gateways for a specific group, separated by membership status
     * This endpoint returns gateways grouped as "in group" and "not in group"
     */
    @GetMapping("/group-resources/group/{groupId}")
    public ResponseEntity<Map<String, List<GatewayEntity>>> getGatewaysForGroupByMembership(@PathVariable String groupId) {
        try {
            System.out.println("Fetching gateways for group by membership, groupId: " + groupId);
            Map<String, List<GatewayEntity>> result = gatewayService.getGatewaysForGroupByMembership(groupId);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to retrieve gateways for group by membership");
        }
    }
} 