package com.dsh.auth.config;

import com.dsh.auth.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1) // Run first to ensure permissions exist before roles are created
public class PermissionDataInitializer implements CommandLineRunner {

    @Autowired
    private PermissionService permissionService;

    @Override
    public void run(String... args) throws Exception {
        // Initialize the required permissions
        initializePermissions();
    }

    private void initializePermissions() {
        // Create gateway permissions
        permissionService.createPermissionIfNotExists(
            "gateway.admin", 
            "Full administrative access to gateway operations"
        );
        
        permissionService.createPermissionIfNotExists(
            "gateway.viewer", 
            "Read-only access to gateway information"
        );
        
        // Create content permissions
        permissionService.createPermissionIfNotExists(
            "content.admin", 
            "Full administrative access to content operations"
        );
        
        permissionService.createPermissionIfNotExists(
            "content.viewer", 
            "Read-only access to content information"
        );

        permissionService.createPermissionIfNotExists(
                "org.admin",
                "Administrative access to full organization management"
        );

        permissionService.createPermissionIfNotExists(
                "portal.admin",
                "Administrative access to portal management across the organization"
        );

        permissionService.createPermissionIfNotExists(
                "portal.super-admin",
                "Super administrative access to portal management across the organization"
        );


        System.out.println("Permission data initialization completed successfully!");
    }
} 