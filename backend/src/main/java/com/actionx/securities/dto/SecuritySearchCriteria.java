package com.actionx.securities.dto;

public record SecuritySearchCriteria(
    String isin,
    String securityId,
    String ticker,
    String securityName,
    String securityType,
    String issuer,
    String country,
    String currency,
    String market,
    String status,
    String query
) {}
