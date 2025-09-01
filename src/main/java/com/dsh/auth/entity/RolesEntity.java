package com.dsh.auth.entity;


import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Document("roles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RolesEntity {

    @Id
    private String id;
    private String name;
    private String description;
    private boolean isCustomRole;
    @NotNull
    private String orgId;

    @DBRef
    private List<PermissionsEntity> permissions;
}
