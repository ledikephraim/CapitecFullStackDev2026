package com.capitec.auth.repo;

import com.capitec.auth.model.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<UserEntity> findByUsername(String username);

    @Query(value = "SELECT nextval('customer_id_seq')", nativeQuery = true)
    Long nextCustomerSequence();
}
