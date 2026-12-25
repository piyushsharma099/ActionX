package com.actionx.batch.processor;

import com.actionx.entitlements.domain.Entitlement;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.positions.domain.Position;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

public class EntitlementItemProcessorTest {
    private EventRepository eventRepository;
    private EntitlementItemProcessor processor;

    @BeforeEach
    public void setup() {
        eventRepository = Mockito.mock(EventRepository.class);
        processor = new EntitlementItemProcessor(eventRepository);
    }

    @Test
    public void testEntitlementCalculation() throws Exception {
        Position position = new Position("ACC-101", "US0378331005", new BigDecimal("10000.0000"), LocalDate.now(), "XML");
        CorporateActionEvent mockEvent = Mockito.mock(CorporateActionEvent.class);
        Mockito.when(mockEvent.getId()).thenReturn(java.util.UUID.randomUUID());
        Mockito.when(eventRepository.findByIsin("US0378331005")).thenReturn(List.of(mockEvent));

        Entitlement entitlement = processor.process(position);

        Assertions.assertNotNull(entitlement);
        Assertions.assertEquals("ACC-101", entitlement.getAccount());
        Assertions.assertEquals("US0378331005", entitlement.getSecurity());
        Assertions.assertEquals(new BigDecimal("2500.00"), entitlement.getGrossEntitlement()); // 10000 * 0.25
        Assertions.assertEquals(new BigDecimal("750.00"), entitlement.getTax());                // 2500 * 30%
        Assertions.assertEquals(new BigDecimal("1750.00"), entitlement.getNetEntitlement());   // 2500 - 750
    }

    @Test
    public void testNullPositionReturnsNull() throws Exception {
        Entitlement entitlement = processor.process(null);
        Assertions.assertNull(entitlement);
    }
}
