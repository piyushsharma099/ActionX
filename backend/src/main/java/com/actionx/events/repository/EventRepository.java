package com.actionx.events.repository;

import com.actionx.events.domain.ActionType;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.domain.Priority;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EventRepository extends JpaRepository<CorporateActionEvent, UUID>, JpaSpecificationExecutor<CorporateActionEvent> {
    Optional<CorporateActionEvent> findByEventRef(String eventRef);
    Optional<CorporateActionEvent> findByEventId(Long eventId);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(MAX(e.eventId), 0) FROM CorporateActionEvent e")
    Long findMaxEventId();

    @org.springframework.data.jpa.repository.Query("SELECT e.status, COUNT(e) FROM CorporateActionEvent e GROUP BY e.status")
    List<Object[]> countByStatusGrouped();

    @org.springframework.data.jpa.repository.Query("SELECT e.actionType, COUNT(e) FROM CorporateActionEvent e GROUP BY e.actionType")
    List<Object[]> countByActionTypeGrouped();

    @org.springframework.data.jpa.repository.Query("SELECT e.corporateActionType, COUNT(e) FROM CorporateActionEvent e GROUP BY e.corporateActionType")
    List<Object[]> countByCorporateActionTypeGrouped();

    List<CorporateActionEvent> findByIsin(String isin);
    boolean existsByEventRef(String eventRef);
    long countByStatus(EventStatus status);
    long countByStatusNot(EventStatus status);
    long countByPriority(Priority priority);
    long countByActionType(ActionType actionType);
    long countByCorporateActionType(com.actionx.events.domain.CorporateActionType caType);
    List<CorporateActionEvent> findTop10ByPaymentDateAfterOrderByPaymentDateAsc(LocalDate date);
    List<CorporateActionEvent> findByActionType(ActionType actionType);
}
