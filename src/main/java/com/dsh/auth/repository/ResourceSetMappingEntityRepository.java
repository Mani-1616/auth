package com.dsh.auth.repository;

import com.dsh.auth.entity.ResourceSetMappingEntity;
import com.dsh.auth.entity.ResourceType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ResourceSetMappingEntityRepository extends MongoRepository<ResourceSetMappingEntity, String> {

    List<ResourceSetMappingEntity> findByOrgId(String orgId);

    List<ResourceSetMappingEntity> findByResourceSetId(String resourceSetId);

    List<ResourceSetMappingEntity> findByResourceSetIdAndResourceType(String resourceSetId, ResourceType resourceType);

    boolean existsByResourceSetIdAndResourceId(String resourceSetId, String resourceId);

    void deleteByResourceSetId(String resourceSetId);
}


