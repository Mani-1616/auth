package com.dsh.auth.entity;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Document("groups")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupsEntity {
    @Id
    private String id;
    private String name;
    @NotNull
    private String orgId;
    private boolean defaultGroup;
    private List<RolesEntity> roles;
    private List<ResourceAccess> resourceAccesses;
}
