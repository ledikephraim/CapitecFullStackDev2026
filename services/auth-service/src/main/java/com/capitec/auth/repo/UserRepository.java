package com.capitec.auth.repo;

import com.capitec.auth.model.UserEntity;
import com.capitec.auth.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<UserEntity> findByUsername(String username);

    boolean existsByRolesContaining(UserRole role);
}
