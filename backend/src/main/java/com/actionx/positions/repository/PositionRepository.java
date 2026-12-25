package com.actionx.positions.repository;

import com.actionx.positions.domain.Position;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PositionRepository extends JpaRepository<Position, UUID> {
    List<Position> findByIsin(String isin);
    List<Position> findByAccount(String account);
    List<Position> findByClientId(UUID clientId);
    List<Position> findByClientRef(String clientRef);
    List<Position> findByAccountId(UUID accountId);
    List<Position> findByIsinOrderByPositionDateDesc(String isin);
    Optional<Position> findFirstByAccountAndIsinAndPositionDate(String account, String isin, LocalDate positionDate);
    Optional<Position> findFirstByAccountAndIsinOrderByPositionDateDesc(String account, String isin);
}
