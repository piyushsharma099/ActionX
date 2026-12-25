package com.actionx.clients.repository;

import com.actionx.clients.domain.Client;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface ClientRepository extends JpaRepository<Client, UUID>, JpaSpecificationExecutor<Client> {
    Optional<Client> findByClientId(String clientId);
    Optional<Client> findByBic(String bic);
    Optional<Client> findByLei(String lei);
    boolean existsByClientId(String clientId);
    boolean existsByBic(String bic);
    long countByStatus(String status);
}
