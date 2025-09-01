package com.dsh.auth.repository;

import com.dsh.auth.entity.GatewayEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface GatewayEntityRepository extends MongoRepository<GatewayEntity, String> {

    List<GatewayEntity> findByOrgId(String orgId);
    
    Optional<GatewayEntity> findByName(String name);
    
    boolean existsByName(String name);
    
    List<GatewayEntity> findByOrgIdAndNameContainingIgnoreCase(String orgId, String name);
} 