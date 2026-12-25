package com.actionx.securities.repository;

import com.actionx.securities.domain.SecurityMaster;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface SecurityMasterRepository extends JpaRepository<SecurityMaster, UUID>, JpaSpecificationExecutor<SecurityMaster> {

    Optional<SecurityMaster> findByIsin(String isin);

    Optional<SecurityMaster> findBySecurityId(String securityId);

    Optional<SecurityMaster> findByTicker(String ticker);

    boolean existsByIsin(String isin);

    boolean existsBySecurityId(String securityId);

    boolean existsByIsinAndIdNot(String isin, UUID id);

    boolean existsBySecurityIdAndIdNot(String securityId, UUID id);

    long countByStatus(String status);
}
