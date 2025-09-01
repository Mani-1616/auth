package com.dsh.auth.repository;

import com.dsh.auth.entity.ResourceSelectionType;
import com.dsh.auth.entity.ResourceSetEntity;
import com.dsh.auth.entity.ResourceType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ResourceSetEntityRepository extends MongoRepository<ResourceSetEntity, String> {

    List<ResourceSetEntity> findByName(String name);
    
    List<ResourceSetEntity> findByOrgId(String orgId);
    
    List<ResourceSetEntity> findByResourceType(ResourceType resourceType);
    
    List<ResourceSetEntity> findByOrgIdAndResourceType(String orgId, ResourceType resourceType);
    
    List<ResourceSetEntity> findByResourceSelectionType(ResourceSelectionType resourceSelectionType);
    
    List<ResourceSetEntity> findByOrgIdAndResourceSelectionType(String orgId, ResourceSelectionType resourceSelectionType);
    
    List<ResourceSetEntity> findByNameContaining(String namePattern);
    
    boolean existsByName(String name);
} 