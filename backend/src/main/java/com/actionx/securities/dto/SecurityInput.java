package com.actionx.securities.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SecurityInput(
    @NotBlank(message = "Security ID is required")
    String securityId,

    @NotBlank(message = "ISIN is required")
    @Pattern(regexp = "^[A-Z]{2}[A-Z0-9]{9}\\d$", message = "Invalid ISIN format (e.g. US0378331005)")
    String isin,

    String ticker,

    @NotBlank(message = "Security name is required")
    String securityName,

    String issuer,

    @NotBlank(message = "Security type is required")
    String securityType,

    @NotBlank(message = "Currency is required")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a valid 3-letter ISO code (e.g. USD, EUR)")
    String currency,

    @NotBlank(message = "Country is required")
    @Pattern(regexp = "^[A-Z]{2}$", message = "Country must be a valid 2-letter ISO code (e.g. US, UK)")
    String country,

    @NotBlank(message = "Market is required")
    String market,

    String status
) {}
