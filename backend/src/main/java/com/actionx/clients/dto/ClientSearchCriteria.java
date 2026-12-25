package com.actionx.clients.dto;

public record ClientSearchCriteria(
    String clientId,
    String name,
    String clientType,
    String bic,
    String lei,
    String country,
    String status,
    String query
) {}
