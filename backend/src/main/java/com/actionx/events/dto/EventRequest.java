package com.actionx.events.dto;

import com.actionx.events.domain.ActionType;
import com.actionx.events.domain.CorporateActionType;
import com.actionx.events.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record EventRequest(
        @NotBlank String eventRef,
        @NotBlank String isin,
        @NotBlank String securityName,
        @NotNull ActionType actionType,
        @NotNull CorporateActionType corporateActionType,
        @NotNull Priority priority,
        String issuer,
        String market,
        String country,
        String currency,
        LocalDate announcementDate,
        LocalDate exDate,
        LocalDate recordDate,
        LocalDate electionDeadline,
        LocalDate paymentDate,
        LocalDate settlementDate
) {}
