package com.dsh.auth.repository;

import com.dsh.auth.entity.GroupsEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface GroupsEntityRepository extends MongoRepository<GroupsEntity, String> {

    List<GroupsEntity> findByName(String name);
    
    List<GroupsEntity> findByOrgId(String orgId);
    
    List<GroupsEntity> findByDefaultGroup(boolean defaultGroup);
    
    List<GroupsEntity> findByOrgIdAndDefaultGroup(String orgId, boolean defaultGroup);
    
    boolean existsByName(String name);
} 