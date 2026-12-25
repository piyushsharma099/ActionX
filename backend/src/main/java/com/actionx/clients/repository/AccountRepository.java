package com.actionx.clients.repository;

import com.actionx.clients.domain.Account;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID>, JpaSpecificationExecutor<Account> {
    Optional<Account> findByAccountId(String accountId);
    List<Account> findByClientId(UUID clientId);
    List<Account> findByClientRef(String clientRef);
    boolean existsByAccountId(String accountId);
    long countByStatus(String status);
}
