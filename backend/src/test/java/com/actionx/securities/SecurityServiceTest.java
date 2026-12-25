package com.actionx.securities;

import com.actionx.audit.service.AuditService;
import com.actionx.common.api.BusinessException;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.dto.SecurityInput;
import com.actionx.securities.repository.SecurityMasterRepository;
import com.actionx.securities.service.SecurityService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

class SecurityServiceTest {

    private SecurityMasterRepository repository;
    private AuditService audit;
    private SecurityService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(SecurityMasterRepository.class);
        audit = Mockito.mock(AuditService.class);
        service = new SecurityService(repository, audit);
    }

    @Test
    void testCreateSecuritySuccess() {
        SecurityInput input = new SecurityInput("SEC-AAPL-001", "US0378331005", "AAPL", "Apple Inc.", "Apple Inc.", "EQUITY", "USD", "US", "US", "ACTIVE");
        Mockito.when(repository.existsByIsin("US0378331005")).thenReturn(false);
        Mockito.when(repository.existsBySecurityId("SEC-AAPL-001")).thenReturn(false);
        Mockito.when(repository.save(ArgumentMatchers.any(SecurityMaster.class))).thenAnswer(i -> i.getArgument(0));

        SecurityMaster created = service.create(input, "admin");
        Assertions.assertNotNull(created);
        Assertions.assertEquals("US0378331005", created.getIsin());
        Assertions.assertEquals("AAPL", created.getTicker());
        Assertions.assertTrue(created.isActive());
    }

    @Test
    void testCreateDuplicateIsinThrowsException() {
        SecurityInput input = new SecurityInput("SEC-AAPL-001", "US0378331005", "AAPL", "Apple Inc.", "Apple Inc.", "EQUITY", "USD", "US", "US", "ACTIVE");
        Mockito.when(repository.existsByIsin("US0378331005")).thenReturn(true);

        BusinessException ex = Assertions.assertThrows(BusinessException.class, () -> service.create(input, "admin"));
        Assertions.assertEquals("DUPLICATE_ISIN", ex.code());
    }

    @Test
    void testDeactivateSecurity() {
        UUID id = UUID.randomUUID();
        SecurityMaster sec = new SecurityMaster("SEC-AAPL-001", "US0378331005", "AAPL", "Apple Inc.", "Apple Inc.", "EQUITY", "USD", "US", "US", "ACTIVE");
        sec.setId(id);

        Mockito.when(repository.findById(id)).thenReturn(Optional.of(sec));
        Mockito.when(repository.save(ArgumentMatchers.any(SecurityMaster.class))).thenAnswer(i -> i.getArgument(0));

        SecurityMaster deactivated = service.deactivate(id, "Deactivating test", "admin");
        Assertions.assertEquals("INACTIVE", deactivated.getStatus());
        Assertions.assertFalse(deactivated.isActive());
    }

    @Test
    void testValidateUnknownSecurityFails() {
        Mockito.when(repository.findByIsin("US9999999999")).thenReturn(Optional.empty());

        SecurityService.SecurityValidationResult res = service.validateSecurityForMessage("US9999999999");
        Assertions.assertFalse(res.valid());
        Assertions.assertEquals("SECURITY_VALIDATION_FAILED", res.status());
        Assertions.assertTrue(res.failureReason().contains("was not found"));
    }

    @Test
    void testValidateInactiveSecurityFails() {
        SecurityMaster sec = new SecurityMaster("SEC-INACTIVE-001", "US0000000099", "INACT", "Inactive Corp", "Inactive", "EQUITY", "USD", "US", "US", "INACTIVE");
        Mockito.when(repository.findByIsin("US0000000099")).thenReturn(Optional.of(sec));

        SecurityService.SecurityValidationResult res = service.validateSecurityForMessage("US0000000099");
        Assertions.assertFalse(res.valid());
        Assertions.assertEquals("SECURITY_VALIDATION_FAILED", res.status());
        Assertions.assertTrue(res.failureReason().contains("exists but is inactive"));
    }

    @Test
    void testValidateActiveSecurityPasses() {
        SecurityMaster sec = new SecurityMaster("SEC-AAPL-001", "US0378331005", "AAPL", "Apple Inc.", "Apple Inc.", "EQUITY", "USD", "US", "US", "ACTIVE");
        Mockito.when(repository.findByIsin("US0378331005")).thenReturn(Optional.of(sec));

        SecurityService.SecurityValidationResult res = service.validateSecurityForMessage("US0378331005");
        Assertions.assertTrue(res.valid());
        Assertions.assertEquals("SECURITY_VALIDATED", res.status());
    }
}
