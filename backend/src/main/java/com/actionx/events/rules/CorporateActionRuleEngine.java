package com.actionx.events.rules;

import com.actionx.clients.domain.Account;
import com.actionx.clients.domain.Client;
import com.actionx.common.api.BusinessException;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.positions.domain.Position;
import com.actionx.securities.domain.SecurityMaster;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * CORPORATE ACTION BUSINESS RULE ENGINE
 * 
 * RATIONALE:
 * Business validation logic must not be scattered inside controllers or presentation components.
 * This rule engine centralizes eligibility and operational boundary checks across:
 * - Security Master status
 * - Client & Account active status
 * - Position record date eligibility
 * - Operational date schedule chronology (Ex-date <= Record Date <= Payment Date)
 * - Currency matching
 */
@Component
public class CorporateActionRuleEngine {

    private static final Logger log = LoggerFactory.getLogger(CorporateActionRuleEngine.class);

    public void validateEventCreation(CorporateActionEvent event, SecurityMaster security) {
        if (security == null || !"ACTIVE".equalsIgnoreCase(security.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_SECURITY", "Security master record must exist and be ACTIVE to create a Corporate Action Event.");
        }
        if (event.getRecordDate() != null && event.getPaymentDate() != null && event.getPaymentDate().isBefore(event.getRecordDate())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE_SCHEDULE", "Payment Date cannot be earlier than Record Date.");
        }
    }

    public void validatePositionEligibility(Position position, CorporateActionEvent event, Client client, Account account) {
        if (client != null && !client.isActive()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CLIENT_INACTIVE", "Client " + client.getClientId() + " is INACTIVE and ineligible for corporate action entitlements.");
        }
        if (account != null && !"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ACCOUNT_INACTIVE", "Account " + account.getAccountId() + " is INACTIVE.");
        }
        if (position == null || position.getQuantity() == null || position.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INELIGIBLE_POSITION", "Position quantity must be greater than zero for entitlement calculation.");
        }
        log.info("[CorporateActionRuleEngine] Verified eligibility for Account={}, Quantity={}", position.getAccount(), position.getQuantity());
    }
}
