package com.dsh.auth.repository;

import com.dsh.auth.entity.UserEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserEntityRepository extends MongoRepository<UserEntity, String> {

    Optional<UserEntity> findByUsername(String username);
    
    Optional<UserEntity> findByEmail(String email);
    
    boolean existsByUsername(String username);
    
    boolean existsByEmail(String email);
    
    List<UserEntity> findByUsernameContainingIgnoreCase(String username);
    
    List<UserEntity> findByEmailContainingIgnoreCase(String email);
} 