package com.dsh.auth.repository;

import com.dsh.auth.entity.PermissionsEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PermissionEntityRepository extends MongoRepository<PermissionsEntity, String> {

    Optional<PermissionsEntity> findByName(String permissionName);
}