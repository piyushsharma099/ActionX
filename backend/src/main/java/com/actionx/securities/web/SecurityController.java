package com.actionx.securities.web;

import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.dto.SecurityInput;
import com.actionx.securities.dto.SecuritySearchCriteria;
import com.actionx.securities.service.SecurityService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API Controller for ActionX Security Master Reference Module.
 */
@RestController
@RequestMapping("/api/securities")
public class SecurityController {

    private static final Logger log = LoggerFactory.getLogger(SecurityController.class);

    private final SecurityService securityService;
    private final EventRepository eventRepository;
    private final SwiftMessageRepository messageRepository;

    public SecurityController(SecurityService securityService, EventRepository eventRepository, SwiftMessageRepository messageRepository) {
        this.securityService = securityService;
        this.eventRepository = eventRepository;
        this.messageRepository = messageRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SECURITY_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public Page<SecurityMaster> search(
            @RequestParam(required = false) String isin,
            @RequestParam(required = false) String securityId,
            @RequestParam(required = false) String ticker,
            @RequestParam(required = false) String securityName,
            @RequestParam(required = false) String securityType,
            @RequestParam(required = false) String issuer,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String currency,
            @RequestParam(required = false) String market,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query,
            Pageable pageable) {
        log.info("[SecurityController] Searching securities with ISIN={}, Ticker={}, Status={}", isin, ticker, status);
        SecuritySearchCriteria criteria = new SecuritySearchCriteria(isin, securityId, ticker, securityName, securityType, issuer, country, currency, market, status, query);
        return securityService.search(criteria, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SECURITY_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public SecurityMaster getById(@PathVariable UUID id) {
        return securityService.findById(id).orElseThrow();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SECURITY_CREATE') or hasRole('ADMIN') or hasRole('CA_OPERATOR')")
    public SecurityMaster create(@Valid @RequestBody SecurityInput input, Principal principal) {
        String username = principal != null ? principal.getName() : "admin";
        log.info("[SecurityController] User {} creating security ISIN={}", username, input.isin());
        return securityService.create(input, username);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SECURITY_EDIT') or hasRole('ADMIN') or hasRole('CA_OPERATOR')")
    public SecurityMaster update(@PathVariable UUID id, @Valid @RequestBody SecurityInput input, Principal principal) {
        String username = principal != null ? principal.getName() : "admin";
        log.info("[SecurityController] User {} updating security ID={}", username, id);
        return securityService.update(id, input, username);
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('SECURITY_DEACTIVATE') or hasRole('ADMIN') or hasRole('CA_OPERATOR')")
    public SecurityMaster deactivate(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> body, Principal principal) {
        String username = principal != null ? principal.getName() : "admin";
        String reason = body != null ? body.get("reason") : "Deactivated by operator";
        log.info("[SecurityController] User {} deactivating security ID={} (Reason: {})", username, id, reason);
        return securityService.deactivate(id, reason, username);
    }

    @GetMapping("/{id}/events")
    @PreAuthorize("hasAuthority('SECURITY_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public List<CorporateActionEvent> getAssociatedEvents(@PathVariable UUID id) {
        SecurityMaster security = securityService.findById(id).orElseThrow();
        Specification<CorporateActionEvent> spec = (root, q, cb) -> cb.or(
            cb.equal(root.get("isin"), security.getIsin()),
            cb.equal(root.get("securityId"), security.getSecurityId())
        );
        return eventRepository.findAll(spec);
    }

    @GetMapping("/{id}/messages")
    @PreAuthorize("hasAuthority('SECURITY_VIEW') or hasAuthority('MESSAGE_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public List<SwiftMessage> getAssociatedMessages(@PathVariable UUID id) {
        SecurityMaster security = securityService.findById(id).orElseThrow();
        // Return messages where rawMessage contains security ISIN or securityId
        Specification<SwiftMessage> spec = (root, q, cb) -> cb.like(root.get("rawMessage"), "%" + security.getIsin() + "%");
        return messageRepository.findAll(spec);
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAuthority('SECURITY_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public Map<String, Object> getMetrics() {
        return securityService.getSecuritiesMetrics();
    }
}
