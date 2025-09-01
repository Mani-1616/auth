package com.dsh.auth.entity;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Mapping between a Resource Set and individual resource IDs (gateways or digital contents)
 * Applies only when resourceSelectionType is SELECTED.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Document("resource_set_mappings")
@CompoundIndexes({
        @CompoundIndex(name = "uniq_resource_set_and_resource", def = "{ 'resourceSetId': 1, 'resourceId': 1 }", unique = true),
        @CompoundIndex(name = "org_lookup", def = "{ 'orgId': 1 }")
})
public class ResourceSetMappingEntity {
    @Id
    private String id;

    @NotNull
    private String orgId;

    @NotNull
    private String resourceSetId;

    @NotNull
    private ResourceType resourceType; // Redundant but useful for querying/validation

    @NotNull
    private String resourceId; // Gateway ID or Digital Content ID depending on resourceType
}


