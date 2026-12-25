package com.actionx.clients.repository;

import com.actionx.clients.domain.Party;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface PartyRepository extends JpaRepository<Party, UUID>, JpaSpecificationExecutor<Party> {
    Optional<Party> findByBic(String bic);
    Optional<Party> findByLei(String lei);
    List<Party> findByPartyType(String partyType);
}
