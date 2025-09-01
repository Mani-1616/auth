package com.dsh.auth.repository;

import com.dsh.auth.entity.RolesEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RolesEntityRepository extends MongoRepository<RolesEntity, String> {

    Optional<RolesEntity> findByName(String roleName);
    
    List<RolesEntity> findByOrgId(String orgId);
    
    List<RolesEntity> findByIsCustomRole(boolean isCustomRole);
    
    List<RolesEntity> findByOrgIdAndIsCustomRole(String orgId, boolean isCustomRole);
    
    boolean existsByName(String roleName);
} 