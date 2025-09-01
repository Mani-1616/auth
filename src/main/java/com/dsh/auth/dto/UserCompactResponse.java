package com.dsh.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserCompactResponse {
    private String userId;
    private boolean portalSuperAdmin;
    private boolean portalAdmin;
    private Map<String, OrgDetails> orgs;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrgDetails {
        private String orgId;
        private String orgName;
        private boolean orgAdmin;
        private List<String> permissions;
        private List<ResourceAccessInfo> resourceAccess;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ResourceAccessInfo {
        private String resourceSetId;
        private String permissionLevel;
    }
} 