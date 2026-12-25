package com.actionx.events;

import com.actionx.common.api.BusinessException;
import com.actionx.events.domain.ActionType;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.CorporateActionType;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.domain.Priority;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class EventStateMachineTest {

    @Test
    void testValidStateTransitions() {
        CorporateActionEvent event = new CorporateActionEvent(
            "AX-DV-2026-TEST", "US0378331005", "Apple Inc.",
            ActionType.MAND, CorporateActionType.DIVIDEND,
            EventStatus.ANNOUNCED, Priority.HIGH
        );

        Assertions.assertEquals(EventStatus.ANNOUNCED, event.getStatus());

        event.updateStatus(EventStatus.VALIDATED);
        Assertions.assertEquals(EventStatus.VALIDATED, event.getStatus());

        event.updateStatus(EventStatus.PENDING_APPROVAL);
        Assertions.assertEquals(EventStatus.PENDING_APPROVAL, event.getStatus());

        event.updateStatus(EventStatus.APPROVED);
        Assertions.assertEquals(EventStatus.APPROVED, event.getStatus());

        event.updateStatus(EventStatus.PENDING_SETTLEMENT);
        Assertions.assertEquals(EventStatus.PENDING_SETTLEMENT, event.getStatus());

        event.updateStatus(EventStatus.FULLY_SETTLED);
        Assertions.assertEquals(EventStatus.FULLY_SETTLED, event.getStatus());

        event.updateStatus(EventStatus.COMPLETED);
        Assertions.assertEquals(EventStatus.COMPLETED, event.getStatus());
    }

    @Test
    void testInvalidStateTransitionThrowsException() {
        CorporateActionEvent event = new CorporateActionEvent(
            "AX-DV-2026-TEST", "US0378331005", "Apple Inc.",
            ActionType.MAND, CorporateActionType.DIVIDEND,
            EventStatus.COMPLETED, Priority.HIGH
        );

        // Transition from COMPLETED -> PENDING_APPROVAL must fail
        BusinessException ex = Assertions.assertThrows(BusinessException.class, () -> {
            event.updateStatus(EventStatus.PENDING_APPROVAL);
        });

        Assertions.assertEquals("INVALID_STATE_TRANSITION", ex.code());
    }
}
