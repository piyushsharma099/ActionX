package com.actionx.ai.mcp;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Security Guard for ActionX MCP (Model Context Protocol) Tools.
 * 
 * CRITICAL SECURITY PRINCIPLE:
 * MCP tools MUST NOT bypass ActionX Security.
 * The Spring Security + JWT + RBAC authorization model remains the strict security boundary.
 * 
 * Before executing an MCP tool, McpSecurityGuard verifies that the authenticated user
 * in SecurityContextHolder holds the required authority.
 */
@Component
public class McpSecurityGuard {
    private static final Logger log = LoggerFactory.getLogger(McpSecurityGuard.class);

    public void enforcePermission(String toolName, String requiredPermission) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            log.warn("MCP Security Guard: Unauthenticated access attempt to tool {}", toolName);
            throw new SecurityException("ACCESS_DENIED: Unauthenticated user cannot execute MCP tool '" + toolName + "'");
        }

        String username = auth.getName();
        List<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        boolean hasRoleAdmin = authorities.contains("ROLE_ADMIN");
        boolean hasPermission = authorities.contains(requiredPermission) || hasRoleAdmin;

        if (!hasPermission) {
            log.warn("MCP Security Guard: Access DENIED for user '{}' attempting tool '{}' (requires '{}')",
                    username, toolName, requiredPermission);
            throw new SecurityException("ACCESS_DENIED: User '" + username + "' lacks required permission '"
                    + requiredPermission + "' to execute MCP tool '" + toolName + "'");
        }

        log.debug("MCP Security Guard: Access GRANTED for user '{}' to execute tool '{}'", username, toolName);
    }
}
