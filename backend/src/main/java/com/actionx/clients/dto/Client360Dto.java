package com.actionx.clients.dto;

import com.actionx.clients.domain.Account;
import com.actionx.clients.domain.Client;
import com.actionx.entitlements.domain.Entitlement;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.instructions.domain.Instruction;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.positions.domain.Position;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.settlement.domain.Settlement;
import java.util.List;

public record Client360Dto(
    Client client,
    List<Account> accounts,
    List<Position> positions,
    List<CorporateActionEvent> corporateActions,
    List<Entitlement> entitlements,
    List<Instruction> instructions,
    List<Settlement> settlements,
    List<ReconciliationBreak> reconciliationBreaks,
    List<SwiftMessage> messages,
    long activeEventsCount
) {}
