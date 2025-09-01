package com.dsh.auth.repository;

import com.dsh.auth.entity.OrgUserEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface OrgUserEntityRepository extends MongoRepository<OrgUserEntity, String> {

    List<OrgUserEntity> findByUserId(String userId);

    List<OrgUserEntity> findByOrgId(String orgId);

    Optional<OrgUserEntity> findByUserIdAndOrgId(String userId, String orgId);

    boolean existsByUserIdAndOrgId(String userId, String orgId);

    void deleteByUserIdAndOrgId(String userId, String orgId);
} 