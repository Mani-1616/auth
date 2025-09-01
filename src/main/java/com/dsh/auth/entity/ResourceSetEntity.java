package com.dsh.auth.entity;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;



@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Document("resource_sets")
public class ResourceSetEntity {
    @Id
    private String id;
    private String name;
    @NotNull
    private String orgId;
    private ResourceSelectionType resourceSelectionType;
    private ResourceType resourceType;
}
