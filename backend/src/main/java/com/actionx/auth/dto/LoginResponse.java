package com.actionx.auth.dto;

import java.time.Instant;
import java.util.Set;

public record LoginResponse(String token, Instant expiresAt, String username, String displayName, Set<String> roles, Set<String> permissions) {}
