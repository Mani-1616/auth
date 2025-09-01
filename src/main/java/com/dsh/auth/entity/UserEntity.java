package com.dsh.auth.entity;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document("users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {
    @Id
    private String id;
    
    @NotNull
    private String username;
    
    @NotNull
    @Email
    private String email;
    
    @NotNull
    private String firstName;
    
    @NotNull
    private String lastName;
    
    private boolean admin = false;
    
    private boolean superAdmin = false;
} 