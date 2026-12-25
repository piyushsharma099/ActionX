package com.actionx.auth.dto;

import java.util.Set;
import java.util.UUID;

public record UserDto(UUID id, String username, String displayName, boolean enabled, Set<String> roles, Set<String> permissions) {}
