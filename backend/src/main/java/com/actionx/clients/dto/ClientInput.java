package com.actionx.clients.dto;

import jakarta.validation.constraints.NotBlank;

public record ClientInput(
    @NotBlank String clientId,
    @NotBlank String name,
    @NotBlank String clientType,
    String bic,
    String lei,
    @NotBlank String country,
    String baseCurrency,
    String status,
    String contactInformation
) {}
