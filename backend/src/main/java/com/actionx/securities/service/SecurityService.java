package com.actionx.securities.service;

import com.actionx.audit.service.AuditService;
import com.actionx.common.api.BusinessException;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.dto.SecurityInput;
import com.actionx.securities.dto.SecuritySearchCriteria;
import com.actionx.securities.repository.SecurityMasterRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service managing ActionX Security Master Reference Data & Validation.
 * 
 * The Security Master acts as the reference-data authority for incoming corporate-action messages.
 * An MT564 message cannot create a normal ActionX event unless its referenced security exists
 * in Securities and is currently ACTIVE.
 * 
 * Securities are never physically deleted if they have associated records; instead,
 * they are set to INACTIVE status.
 */
@Service
public class SecurityService {

    private static final Logger log = LoggerFactory.getLogger(SecurityService.class);

    private final SecurityMasterRepository repository;
    private final AuditService audit;

    public SecurityService(SecurityMasterRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    /**
     * Search securities with flexible multi-field filtering.
     */
    @Transactional(readOnly = true)
    public Page<SecurityMaster> search(SecuritySearchCriteria criteria, Pageable pageable) {
        Specification<SecurityMaster> spec = (root, q, cb) -> cb.conjunction();

        if (criteria != null) {
            if (criteria.isin() != null && !criteria.isin().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("isin")), "%" + criteria.isin().trim().toLowerCase() + "%"));
            }
            if (criteria.securityId() != null && !criteria.securityId().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("securityId")), "%" + criteria.securityId().trim().toLowerCase() + "%"));
            }
            if (criteria.ticker() != null && !criteria.ticker().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("ticker")), "%" + criteria.ticker().trim().toLowerCase() + "%"));
            }
            if (criteria.securityName() != null && !criteria.securityName().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("securityName")), "%" + criteria.securityName().trim().toLowerCase() + "%"));
            }
            if (criteria.securityType() != null && !criteria.securityType().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("securityType"), criteria.securityType().trim()));
            }
            if (criteria.issuer() != null && !criteria.issuer().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("issuer")), "%" + criteria.issuer().trim().toLowerCase() + "%"));
            }
            if (criteria.country() != null && !criteria.country().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("country"), criteria.country().trim()));
            }
            if (criteria.currency() != null && !criteria.currency().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("currency"), criteria.currency().trim()));
            }
            if (criteria.market() != null && !criteria.market().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("market"), criteria.market().trim()));
            }
            if (criteria.status() != null && !criteria.status().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), criteria.status().trim()));
            }
            if (criteria.query() != null && !criteria.query().isBlank()) {
                String term = "%" + criteria.query().trim().toLowerCase() + "%";
                spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("isin")), term),
                    cb.like(cb.lower(root.get("securityId")), term),
                    cb.like(cb.lower(root.get("ticker")), term),
                    cb.like(cb.lower(root.get("securityName")), term),
                    cb.like(cb.lower(root.get("issuer")), term)
                ));
            }
        }

        return repository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Optional<SecurityMaster> findById(UUID id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<SecurityMaster> findByIsin(String isin) {
        if (isin == null || isin.isBlank()) return Optional.empty();
        return repository.findByIsin(isin.trim());
    }

    @Transactional(readOnly = true)
    public Optional<SecurityMaster> findBySecurityId(String securityId) {
        if (securityId == null || securityId.isBlank()) return Optional.empty();
        return repository.findBySecurityId(securityId.trim());
    }

    /**
     * Create a new security record in the Security Master database.
     * Enforces uniqueness on ISIN and Security ID.
     */
    @Transactional
    public SecurityMaster create(SecurityInput input, String username) {
        log.info("[SecurityService] Creating new security ISIN={}, SecurityID={}", input.isin(), input.securityId());

        if (repository.existsByIsin(input.isin().trim())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_ISIN", "A security with ISIN " + input.isin() + " already exists.");
        }
        if (repository.existsBySecurityId(input.securityId().trim())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_SECURITY_ID", "A security with Security ID " + input.securityId() + " already exists.");
        }

        SecurityMaster security = new SecurityMaster(
            input.securityId().trim(),
            input.isin().trim(),
            input.ticker() != null ? input.ticker().trim().toUpperCase() : null,
            input.securityName().trim(),
            input.issuer() != null ? input.issuer().trim() : input.securityName().trim(),
            input.securityType().trim().toUpperCase(),
            input.currency().trim().toUpperCase(),
            input.country().trim().toUpperCase(),
            input.market().trim().toUpperCase(),
            input.status() != null && !input.status().isBlank() ? input.status().trim().toUpperCase() : "ACTIVE"
        );

        SecurityMaster saved = repository.save(security);

        audit.record(
            "SECURITY",
            saved.getIsin(),
            "SECURITY_CREATED",
            null,
            "ACTIVE",
            "Security created: " + saved.getSecurityName() + " (" + saved.getIsin() + ")",
            "security-service"
        );

        return saved;
    }

    /**
     * Update an existing security master record.
     */
    @Transactional
    public SecurityMaster update(UUID id, SecurityInput input, String username) {
        log.info("[SecurityService] Updating security ID={}", id);

        SecurityMaster security = repository.findById(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SECURITY_NOT_FOUND", "Security not found with ID: " + id));

        if (repository.existsByIsinAndIdNot(input.isin().trim(), id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_ISIN", "Another security with ISIN " + input.isin() + " already exists.");
        }
        if (repository.existsBySecurityIdAndIdNot(input.securityId().trim(), id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_SECURITY_ID", "Another security with Security ID " + input.securityId() + " already exists.");
        }

        String oldState = String.format("ISIN=%s, Name=%s, Status=%s", security.getIsin(), security.getSecurityName(), security.getStatus());

        security.setSecurityId(input.securityId().trim());
        security.setIsin(input.isin().trim());
        security.setTicker(input.ticker() != null ? input.ticker().trim().toUpperCase() : null);
        security.setSecurityName(input.securityName().trim());
        security.setIssuer(input.issuer() != null ? input.issuer().trim() : input.securityName().trim());
        security.setSecurityType(input.securityType().trim().toUpperCase());
        security.setCurrency(input.currency().trim().toUpperCase());
        security.setCountry(input.country().trim().toUpperCase());
        security.setMarket(input.market().trim().toUpperCase());
        if (input.status() != null && !input.status().isBlank()) {
            security.setStatus(input.status().trim().toUpperCase());
        }

        SecurityMaster saved = repository.save(security);

        String newState = String.format("ISIN=%s, Name=%s, Status=%s", saved.getIsin(), saved.getSecurityName(), saved.getStatus());

        audit.record(
            "SECURITY",
            saved.getIsin(),
            "SECURITY_UPDATED",
            oldState,
            newState,
            "Security updated by user " + (username != null ? username : "system"),
            "security-service"
        );

        return saved;
    }

    /**
     * Soft delete/deactivate security by setting status to INACTIVE.
     */
    @Transactional
    public SecurityMaster deactivate(UUID id, String reason, String username) {
        log.info("[SecurityService] Deactivating security ID={}", id);

        SecurityMaster security = repository.findById(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SECURITY_NOT_FOUND", "Security not found with ID: " + id));

        security.setStatus("INACTIVE");
        SecurityMaster saved = repository.save(security);

        audit.record(
            "SECURITY",
            saved.getIsin(),
            "SECURITY_DEACTIVATED",
            "ACTIVE",
            "INACTIVE",
            reason != null ? reason : "Deactivated via Security Master UI",
            "security-service"
        );

        return saved;
    }

    /**
     * Security Master lookup & validation for incoming SWIFT messages (MT564).
     */
    @Transactional(readOnly = true)
    public SecurityValidationResult validateSecurityForMessage(String isin) {
        if (isin == null || isin.isBlank()) {
            return new SecurityValidationResult(false, "SECURITY_VALIDATION_FAILED", "ISIN field (:35B:) was missing or empty in SWIFT message.", null);
        }

        Optional<SecurityMaster> opt = repository.findByIsin(isin.trim());
        if (opt.isEmpty()) {
            String failureReason = "Security with ISIN " + isin.trim() + " was not found in ActionX Securities.";
            return new SecurityValidationResult(false, "SECURITY_VALIDATION_FAILED", failureReason, null);
        }

        SecurityMaster security = opt.get();
        if (!security.isActive()) {
            String failureReason = "Security " + isin.trim() + " exists but is inactive.";
            return new SecurityValidationResult(false, "SECURITY_VALIDATION_FAILED", failureReason, security);
        }

        return new SecurityValidationResult(true, "SECURITY_VALIDATED", "Security validation passed successfully.", security);
    }

    /**
     * Dashboard aggregations for Securities.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getSecuritiesMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        long total = repository.count();
        long active = repository.countByStatus("ACTIVE");
        long inactive = repository.countByStatus("INACTIVE");

        metrics.put("totalSecurities", total);
        metrics.put("activeSecurities", active);
        metrics.put("inactiveSecurities", inactive);
        return metrics;
    }

    public record SecurityValidationResult(
        boolean valid,
        String status,
        String failureReason,
        SecurityMaster security
    ) {}
}
