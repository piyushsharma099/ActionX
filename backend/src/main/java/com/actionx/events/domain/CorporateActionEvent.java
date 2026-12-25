package com.actionx.events.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "corporate_action_events")
public class CorporateActionEvent extends BaseEntity {
    @Column(name = "event_id")
    private Long eventId;

    @Column(nullable = false, unique = true)
    private String eventRef;
    private String messageRef;
    private String securityId;
    private String isin;
    private String securityName;
    private String issuer;
    private String market;
    private String country;
    private String currency;
    @Enumerated(EnumType.STRING)
    private ActionType actionType;
    @Enumerated(EnumType.STRING)
    private CorporateActionType corporateActionType;
    @Enumerated(EnumType.STRING)
    private EventStatus status;
    @Enumerated(EnumType.STRING)
    private Priority priority;
    private LocalDate announcementDate;
    private LocalDate exDate;
    private LocalDate recordDate;
    private LocalDate electionDeadline;
    private LocalDate paymentDate;
    private LocalDate settlementDate;

    protected CorporateActionEvent() {}

    public CorporateActionEvent(String eventRef, String isin, String securityName, ActionType actionType,
                                CorporateActionType corporateActionType, EventStatus status, Priority priority) {
        this.eventRef = eventRef;
        this.isin = isin;
        this.securityName = securityName;
        this.actionType = actionType;
        this.corporateActionType = corporateActionType;
        this.status = status;
        this.priority = priority;
    }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public String getEventRef() { return eventRef; }
    public String getMessageRef() { return messageRef; }
    public String getSecurityId() { return securityId; }
    public void setSecurityId(String securityId) { this.securityId = securityId; }
    public String getIsin() { return isin; }
    public String getSecurityName() { return securityName; }
    public String getIssuer() { return issuer; }
    public String getMarket() { return market; }
    public String getCountry() { return country; }
    public String getCurrency() { return currency; }
    public ActionType getActionType() { return actionType; }
    public CorporateActionType getCorporateActionType() { return corporateActionType; }
    public EventStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public LocalDate getAnnouncementDate() { return announcementDate; }
    public LocalDate getExDate() { return exDate; }
    public LocalDate getRecordDate() { return recordDate; }
    public LocalDate getElectionDeadline() { return electionDeadline; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public LocalDate getSettlementDate() { return settlementDate; }

    public void enrich(String messageRef, String securityId, String issuer, String market, String country, String currency,
                       LocalDate announcementDate, LocalDate exDate, LocalDate recordDate, LocalDate electionDeadline,
                       LocalDate paymentDate, LocalDate settlementDate) {
        this.messageRef = messageRef;
        this.securityId = securityId;
        this.issuer = issuer;
        this.market = market;
        this.country = country;
        this.currency = currency;
        this.announcementDate = announcementDate;
        this.exDate = exDate;
        this.recordDate = recordDate;
        this.electionDeadline = electionDeadline;
        this.paymentDate = paymentDate;
        this.settlementDate = settlementDate;
    }

    public void setMessageRef(String messageRef) { this.messageRef = messageRef; }
    public void setIssuer(String issuer) { this.issuer = issuer; }
    public void setMarket(String market) { this.market = market; }
    public void setCountry(String country) { this.country = country; }
    public void setCurrency(String currency) { this.currency = currency; }
    public void setAnnouncementDate(LocalDate announcementDate) { this.announcementDate = announcementDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
    public void setPaymentDate(LocalDate paymentDate) { this.paymentDate = paymentDate; }

    public void updateStatus(EventStatus status) {
        EventStateMachine.validateTransition(this.status, status);
        this.status = status;
    }
    public void updatePriority(Priority priority) { this.priority = priority; }
}
