package com.dsh.auth.repository;

import com.dsh.auth.entity.ContentsEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface DigitalContentsEntityRepository extends MongoRepository<ContentsEntity, String> {

    List<ContentsEntity> findByOrgId(String orgId);
    
    Optional<ContentsEntity> findByName(String name);
    
    boolean existsByName(String name);
    
    List<ContentsEntity> findByOrgIdAndNameContainingIgnoreCase(String orgId, String name);
} 