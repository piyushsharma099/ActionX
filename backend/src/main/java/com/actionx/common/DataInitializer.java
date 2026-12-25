package com.actionx.common;

import com.actionx.auth.domain.AppUser;
import com.actionx.auth.domain.Permission;
import com.actionx.auth.domain.Role;
import com.actionx.auth.repository.PermissionRepository;
import com.actionx.auth.repository.RoleRepository;
import com.actionx.auth.repository.UserRepository;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Security Data Initializer.
 * Ensures security roles, permissions, and user accounts are properly synchronized with BCrypt passwords.
 */
@Configuration
public class DataInitializer {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seed(PermissionRepository permissions, RoleRepository roles, UserRepository users,
                           com.actionx.events.repository.EventRepository eventRepo,
                           PasswordEncoder encoder, Environment env) {
        return args -> {
            seedSecurity(permissions, roles, users, encoder, env);
            log.info("Security roles, permissions, and user accounts synchronized successfully.");

            // Backfill sequential event_id for any existing corporate action events
            List<com.actionx.events.domain.CorporateActionEvent> unassigned = eventRepo.findAll().stream()
                    .filter(e -> e.getEventId() == null)
                    .collect(java.util.stream.Collectors.toList());
            if (!unassigned.isEmpty()) {
                long maxId = eventRepo.findMaxEventId();
                for (var event : unassigned) {
                    maxId++;
                    event.setEventId(maxId);
                    eventRepo.save(event);
                }
                log.info("Assigned sequential event_id to {} existing corporate action events.", unassigned.size());
            }
        };
    }

    private void seedSecurity(PermissionRepository permissionRepo, RoleRepository roleRepo, UserRepository userRepo,
                              PasswordEncoder encoder, Environment env) {
        List<String> names = List.of("EVENT_VIEW", "EVENT_CREATE", "EVENT_EDIT", "EVENT_APPROVE", "MESSAGE_VIEW", "MESSAGE_PROCESS",
                "ENTITLEMENT_VIEW", "ENTITLEMENT_PROCESS", "INSTRUCTION_VIEW", "INSTRUCTION_PROCESS",
                "SETTLEMENT_VIEW", "SETTLEMENT_PROCESS", "RECON_VIEW", "RECON_ASSIGN", "RECON_RESOLVE",
                "USER_VIEW", "USER_MANAGE", "AI_USE", "AI_APPROVE",
                "SECURITY_VIEW", "SECURITY_CREATE", "SECURITY_EDIT", "SECURITY_DEACTIVATE");
        
        Map<String, Permission> perms = names.stream()
                .map(name -> permissionRepo.findByName(name).orElseGet(() -> permissionRepo.save(new Permission(name, name.replace('_', ' ').toLowerCase()))))
                .collect(java.util.stream.Collectors.toMap(Permission::getName, permission -> permission));

        Role admin = getOrCreateRole(roleRepo, "ADMIN", "Administrative access", perms, names);
        Role operator = getOrCreateRole(roleRepo, "CA_OPERATOR", "Corporate action operations", perms,
                List.of("EVENT_VIEW", "EVENT_CREATE", "MESSAGE_VIEW", "MESSAGE_PROCESS", "ENTITLEMENT_VIEW", "ENTITLEMENT_PROCESS", "INSTRUCTION_VIEW", "SECURITY_VIEW", "SECURITY_CREATE", "SECURITY_EDIT", "SECURITY_DEACTIVATE"));
        Role supervisor = getOrCreateRole(roleRepo, "CA_SUPERVISOR", "Approval capabilities", perms,
                List.of("EVENT_VIEW", "EVENT_APPROVE", "MESSAGE_VIEW", "MESSAGE_PROCESS", "ENTITLEMENT_VIEW", "AI_USE", "AI_APPROVE", "SECURITY_VIEW"));
        Role settlement = getOrCreateRole(roleRepo, "SETTLEMENT_OPERATOR", "Settlement operations", perms,
                List.of("EVENT_VIEW", "SETTLEMENT_VIEW", "SETTLEMENT_PROCESS", "SECURITY_VIEW"));
        Role recon = getOrCreateRole(roleRepo, "RECON_OPERATOR", "Reconciliation operations", perms,
                List.of("EVENT_VIEW", "RECON_VIEW", "RECON_ASSIGN", "RECON_RESOLVE", "AI_USE", "SECURITY_VIEW"));
        Role viewer = getOrCreateRole(roleRepo, "VIEWER", "Read-only", perms,
                List.of("EVENT_VIEW", "MESSAGE_VIEW", "ENTITLEMENT_VIEW", "INSTRUCTION_VIEW", "SETTLEMENT_VIEW", "RECON_VIEW", "SECURITY_VIEW"));

        syncUser(userRepo, encoder, "admin", envPassword(env, "admin", "ACTIONX_ADMIN_PASSWORD", "AdminSecurePass2026!"), "ActionX Admin", admin);
        syncUser(userRepo, encoder, "operator", envPassword(env, "operator", "ACTIONX_OPERATOR_PASSWORD", "OperatorSecurePass2026!"), "CA Operator", operator);
        syncUser(userRepo, encoder, "supervisor", envPassword(env, "supervisor", "ACTIONX_SUPERVISOR_PASSWORD", "SupervisorSecurePass2026!"), "CA Supervisor", supervisor);
        syncUser(userRepo, encoder, "recon", envPassword(env, "recon", "ACTIONX_RECON_PASSWORD", "ReconSecurePass2026!"), "Recon Analyst", recon);
        syncUser(userRepo, encoder, "viewer", envPassword(env, "viewer", "ACTIONX_VIEWER_PASSWORD", "ViewerSecurePass2026!"), "Read Only Viewer", viewer);
    }

    private Role getOrCreateRole(RoleRepository roleRepo, String name, String description, Map<String, Permission> all, List<String> permissions) {
        Role role = roleRepo.findByName(name).orElseGet(() -> new Role(name, description));
        permissions.forEach(permission -> {
            Permission p = all.get(permission);
            if (p != null && role.getPermissions().stream().noneMatch(existing -> existing.getName().equals(permission))) {
                role.addPermission(p);
            }
        });
        return roleRepo.save(role);
    }

    private void syncUser(UserRepository userRepo, PasswordEncoder encoder, String username, String password, String displayName, Role role) {
        AppUser user = userRepo.findByUsername(username).orElse(null);
        if (user != null) {
            user.setPasswordHash(encoder.encode(password));
            if (user.getRoles().stream().noneMatch(r -> r.getName().equals(role.getName()))) {
                user.addRole(role);
            }
            userRepo.save(user);
        } else {
            AppUser newUser = new AppUser(username, encoder.encode(password), displayName);
            newUser.addRole(role);
            userRepo.save(newUser);
        }
    }

    private String envPassword(Environment env, String username, String key, String defaultPassword) {
        String value = env.getProperty(key);
        if (value != null && !value.isBlank() && !value.contains("replace-with")) {
            return value;
        }
        return defaultPassword;
    }
}
