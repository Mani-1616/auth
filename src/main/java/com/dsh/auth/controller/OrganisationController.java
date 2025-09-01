package com.dsh.auth.controller;

import com.dsh.auth.entity.OrganisationEntity;
import com.dsh.auth.service.OrganisationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/organisations")
public class OrganisationController {

    @Autowired
    private OrganisationService organisationService;

    /**
     * Create a new organisation with default resource sets and groups
     */
    @PostMapping
    public ResponseEntity<OrganisationEntity> createOrganisation(@RequestBody OrganisationEntity organisation) {
        try {
            OrganisationEntity createdOrganisation = organisationService.createOrganisation(organisation);
            return new ResponseEntity<>(createdOrganisation, HttpStatus.CREATED);
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create organisation");
        }
    }

    /**
     * Get all organisations
     */
    @GetMapping
    public ResponseEntity<List<OrganisationEntity>> getAllOrganisations() {
        List<OrganisationEntity> organisations = organisationService.getAllOrganisations();
        return new ResponseEntity<>(organisations, HttpStatus.OK);
    }

    /**
     * Get organisation by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrganisationEntity> getOrganisationById(@PathVariable String id) {
        Optional<OrganisationEntity> organisation = organisationService.getOrganisationById(id);
        return organisation.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Get organisation by name
     */
    @GetMapping("/name/{name}")
    public ResponseEntity<OrganisationEntity> getOrganisationByName(@PathVariable String name) {
        Optional<OrganisationEntity> organisation = organisationService.getOrganisationByName(name);
        return organisation.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Update organisation
     */
    @PutMapping("/{id}")
    public ResponseEntity<OrganisationEntity> updateOrganisation(@PathVariable String id, 
                                                                                 @RequestBody OrganisationEntity organisationDetails) {
        try {
            OrganisationEntity updatedOrganisation = organisationService.updateOrganisation(id, organisationDetails);
            return new ResponseEntity<>(updatedOrganisation, HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Organisation not found");
        }
    }

    /**
     * Delete organisation
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrganisation(@PathVariable String id) {
        try {
            organisationService.deleteOrganisation(id);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (RuntimeException e) {
            throw new RuntimeException("Organisation not found");
        }
    }

    /**
     * Check if organisation exists by name
     */
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> checkOrganisationExists(@PathVariable String name) {
        boolean exists = organisationService.existsByName(name);
        return new ResponseEntity<>(exists, HttpStatus.OK);
    }
} 