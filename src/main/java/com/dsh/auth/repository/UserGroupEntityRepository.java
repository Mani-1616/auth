package com.dsh.auth.repository;

import com.dsh.auth.entity.UserGroupEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserGroupEntityRepository extends MongoRepository<UserGroupEntity, String> {

    List<UserGroupEntity> findByUserId(String userId);

    List<UserGroupEntity> findByGroupId(String groupId);
    
    List<UserGroupEntity> findByOrgId(String orgId);
    
    Optional<UserGroupEntity> findByUserIdAndGroupId(String userId, String groupId);
    
    boolean existsByUserIdAndGroupId(String userId, String groupId);
    
    void deleteByUserIdAndGroupId(String userId, String groupId);
} 