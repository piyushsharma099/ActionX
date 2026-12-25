package com.actionx.ai.mcp;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public class McpSecurityTest {
    private McpSecurityGuard securityGuard;

    @BeforeEach
    public void setup() {
        securityGuard = new McpSecurityGuard();
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testAuthorizedUserPermitted() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "operator", "password", List.of(new SimpleGrantedAuthority("EVENT_VIEW"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        Assertions.assertDoesNotThrow(() -> securityGuard.enforcePermission("get_event", "EVENT_VIEW"));
    }

    @Test
    public void testUnauthorizedUserDenied() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "viewer", "password", List.of(new SimpleGrantedAuthority("EVENT_VIEW"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        SecurityException ex = Assertions.assertThrows(SecurityException.class, () ->
                securityGuard.enforcePermission("search_reconciliation_breaks", "RECON_VIEW")
        );

        Assertions.assertTrue(ex.getMessage().contains("ACCESS_DENIED"));
        Assertions.assertTrue(ex.getMessage().contains("viewer"));
        Assertions.assertTrue(ex.getMessage().contains("RECON_VIEW"));
    }

    @Test
    public void testUnauthenticatedUserDenied() {
        SecurityException ex = Assertions.assertThrows(SecurityException.class, () ->
                securityGuard.enforcePermission("get_event", "EVENT_VIEW")
        );

        Assertions.assertTrue(ex.getMessage().contains("ACCESS_DENIED"));
    }
}
