package com.capitec.transaction.repo;

import com.capitec.transaction.model.AccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    List<AccountEntity> findAllByCustomerIdOrderByCreatedAtAsc(UUID customerId);

    Optional<AccountEntity> findByIdAndCustomerId(UUID id, UUID customerId);

    boolean existsByIdAndCustomerId(UUID id, UUID customerId);

    boolean existsByAccountNumber(String accountNumber);
}
