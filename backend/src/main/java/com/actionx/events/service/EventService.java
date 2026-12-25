package com.actionx.events.service;

import com.actionx.audit.service.AuditService;
import com.actionx.common.api.BusinessException;
import com.actionx.events.domain.ActionType;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.CorporateActionType;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.domain.Priority;
import com.actionx.events.dto.EventRequest;
import com.actionx.events.repository.EventRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {
    private final EventRepository events;
    private final AuditService audit;

    public EventService(EventRepository events, AuditService audit) {
        this.events = events;
        this.audit = audit;
    }

    public Page<CorporateActionEvent> search(
            Long eventId, String eventRef, String messageRef, String securityId, String isin, String issuer,
            List<String> market, String country, List<String> currency,
            List<ActionType> actionType, List<CorporateActionType> corporateActionType,
            List<EventStatus> status, List<Priority> priority,
            LocalDate announcementDateFrom, LocalDate announcementDateTo,
            LocalDate exDateFrom, LocalDate exDateTo,
            LocalDate recordDateFrom, LocalDate recordDateTo,
            LocalDate electionDeadlineFrom, LocalDate electionDeadlineTo,
            LocalDate paymentDateFrom, LocalDate paymentDateTo,
            LocalDate settlementDateFrom, LocalDate settlementDateTo,
            Pageable pageable) {

        Specification<CorporateActionEvent> spec = Specification.where(null);

        if (eventId != null)
            spec = spec.and((root, q, cb) -> cb.equal(root.get("eventId"), eventId));
        if (eventRef != null && !eventRef.isBlank())
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("eventRef")), "%" + eventRef.toLowerCase() + "%"));
        if (messageRef != null && !messageRef.isBlank())
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("messageRef")), "%" + messageRef.toLowerCase() + "%"));
        if (securityId != null && !securityId.isBlank())
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("securityId")), "%" + securityId.toLowerCase() + "%"));
        if (isin != null && !isin.isBlank())
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("isin")), "%" + isin.toLowerCase() + "%"));
        if (issuer != null && !issuer.isBlank())
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("issuer")), "%" + issuer.toLowerCase() + "%"));
        // Multi-select dropdown filters: follow OR criteria across multiple dropdowns
        Specification<CorporateActionEvent> multiDropdownSpec = null;

        if (market != null && !market.isEmpty()) {
            Specification<CorporateActionEvent> s = (root, q, cb) -> root.get("market").in(market);
            multiDropdownSpec = (multiDropdownSpec == null) ? s : multiDropdownSpec.or(s);
        }
        if (currency != null && !currency.isEmpty()) {
            Specification<CorporateActionEvent> s = (root, q, cb) -> root.get("currency").in(currency);
            multiDropdownSpec = (multiDropdownSpec == null) ? s : multiDropdownSpec.or(s);
        }
        if (actionType != null && !actionType.isEmpty()) {
            Specification<CorporateActionEvent> s = (root, q, cb) -> root.get("actionType").in(actionType);
            multiDropdownSpec = (multiDropdownSpec == null) ? s : multiDropdownSpec.or(s);
        }
        if (corporateActionType != null && !corporateActionType.isEmpty()) {
            Specification<CorporateActionEvent> s = (root, q, cb) -> root.get("corporateActionType").in(corporateActionType);
            multiDropdownSpec = (multiDropdownSpec == null) ? s : multiDropdownSpec.or(s);
        }
        if (status != null && !status.isEmpty()) {
            Specification<CorporateActionEvent> s = (root, q, cb) -> root.get("status").in(status);
            multiDropdownSpec = (multiDropdownSpec == null) ? s : multiDropdownSpec.or(s);
        }
        if (priority != null && !priority.isEmpty()) {
            Specification<CorporateActionEvent> s = (root, q, cb) -> root.get("priority").in(priority);
            multiDropdownSpec = (multiDropdownSpec == null) ? s : multiDropdownSpec.or(s);
        }

        if (multiDropdownSpec != null) {
            spec = spec.and(multiDropdownSpec);
        }

        if (announcementDateFrom != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("announcementDate"), announcementDateFrom));
        if (announcementDateTo != null)
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("announcementDate"), announcementDateTo));

        if (exDateFrom != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("exDate"), exDateFrom));
        if (exDateTo != null)
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("exDate"), exDateTo));

        if (recordDateFrom != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("recordDate"), recordDateFrom));
        if (recordDateTo != null)
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("recordDate"), recordDateTo));

        if (electionDeadlineFrom != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("electionDeadline"), electionDeadlineFrom));
        if (electionDeadlineTo != null)
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("electionDeadline"), electionDeadlineTo));

        if (paymentDateFrom != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("paymentDate"), paymentDateFrom));
        if (paymentDateTo != null)
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("paymentDate"), paymentDateTo));

        if (settlementDateFrom != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("settlementDate"), settlementDateFrom));
        if (settlementDateTo != null)
            spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("settlementDate"), settlementDateTo));

        return events.findAll(spec, pageable);
    }

    @Transactional
    public CorporateActionEvent create(EventRequest request) {
        validateDates(request.recordDate(), request.electionDeadline(), request.paymentDate());
        if (events.existsByEventRef(request.eventRef())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_EVENT", "Event reference already exists");
        }
        CorporateActionEvent event = new CorporateActionEvent(request.eventRef(), request.isin(), request.securityName(),
                request.actionType(), request.corporateActionType(), EventStatus.PENDING_APPROVAL, request.priority());
        event.enrich(null, request.isin(), request.issuer(), request.market(), request.country(), request.currency(),
                request.announcementDate(), request.exDate(), request.recordDate(), request.electionDeadline(),
                request.paymentDate(), request.settlementDate());
        
        Long nextEventId = events.findMaxEventId() + 1;
        event.setEventId(nextEventId);

        CorporateActionEvent saved = events.save(event);
        audit.record("EVENT", saved.getEventRef(), "EVENT_CREATED", null, saved.getStatus().name(), "Manual event creation", "event-service");
        return saved;
    }

    @Transactional
    public CorporateActionEvent update(UUID id, EventRequest request) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        validateDates(request.recordDate(), request.electionDeadline(), request.paymentDate());
        String oldState = String.format("status=%s priority=%s paymentDate=%s recordDate=%s",
                event.getStatus(), event.getPriority(), event.getPaymentDate(), event.getRecordDate());
        event.enrich(event.getMessageRef(), request.isin(), request.issuer(), request.market(), request.country(), request.currency(),
                request.announcementDate(), request.exDate(), request.recordDate(), request.electionDeadline(),
                request.paymentDate(), request.settlementDate());
        if (request.priority() != null) event.updatePriority(request.priority());
        CorporateActionEvent saved = events.save(event);
        String newState = String.format("status=%s priority=%s paymentDate=%s recordDate=%s",
                saved.getStatus(), saved.getPriority(), saved.getPaymentDate(), saved.getRecordDate());
        audit.record("EVENT", saved.getEventRef(), "EVENT_EDITED", oldState, newState, "Authorized event fields modification", "event-service");
        return saved;
    }

    @Transactional
    public CorporateActionEvent approve(UUID id) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        if (event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "EVENT_COMPLETED", "Completed events cannot be approved again");
        }
        EventStatus old = event.getStatus();
        if (event.getActionType() == ActionType.MAND) {
            event.updateStatus(EventStatus.APPROVED);
        } else {
            event.updateStatus(EventStatus.PENDING_INSTRUCTION);
        }
        audit.record("EVENT", event.getEventRef(), "EVENT_APPROVED", old.name(), event.getStatus().name(), "Supervisor approval", "event-service");
        return event;
    }

    private void validateDates(LocalDate recordDate, LocalDate electionDeadline, LocalDate paymentDate) {
        if (recordDate != null && paymentDate != null && paymentDate.isBefore(recordDate)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_EVENT_DATES", "Payment date cannot precede record date");
        }
        if (electionDeadline != null && paymentDate != null && electionDeadline.isAfter(paymentDate)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_EVENT_DATES", "Election deadline cannot be after payment date");
        }
    }
}
