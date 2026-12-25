package com.actionx.auth;

import com.actionx.audit.service.AuditService;
import com.actionx.auth.domain.AppUser;
import com.actionx.auth.domain.Permission;
import com.actionx.auth.domain.Role;
import com.actionx.auth.dto.UserDto;
import com.actionx.auth.repository.PermissionRepository;
import com.actionx.auth.repository.RoleRepository;
import com.actionx.auth.repository.UserRepository;
import com.actionx.auth.service.AuthService;
import com.actionx.common.api.BusinessException;
import jakarta.validation.Valid;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdministrationController {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final AuthService authService;
    private final AuditService audit;
    private final PasswordEncoder encoder;

    public AdministrationController(UserRepository users, RoleRepository roles, PermissionRepository permissions,
                                    AuthService authService, AuditService audit, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.permissions = permissions;
        this.authService = authService;
        this.audit = audit;
        this.encoder = encoder;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    List<UserDto> users() {
        return users.findAll().stream().map(authService::toDto).toList();
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    List<Role> roles() {
        return roles.findAll();
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    List<Permission> permissions() {
        return permissions.findAll();
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    UserDto createUser(@RequestBody CreateUserRequest req) {
        if (users.existsByUsername(req.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_USER", "Username already exists");
        }
        AppUser user = new AppUser(req.username(), encoder.encode(req.password()), req.displayName());
        if (req.roleNames() != null) {
            for (String rName : req.roleNames()) {
                roles.findByName(rName).ifPresent(user::addRole);
            }
        }
        AppUser saved = users.save(user);
        audit.record("USER", saved.getUsername(), "USER_CREATED", null, saved.getRoles().toString(), "Admin user creation", "admin-service");
        return authService.toDto(saved);
    }

    @PutMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    UserDto updateUserRoles(@PathVariable UUID userId, @RequestBody UpdateRolesRequest req) {
        AppUser user = users.findById(userId).orElseThrow();
        String oldRoles = user.getRoles().stream().map(Role::getName).toList().toString();
        Set<Role> updated = new HashSet<>();
        if (req.roleNames() != null) {
            for (String rName : req.roleNames()) {
                roles.findByName(rName).ifPresent(updated::add);
            }
        }
        user.setRoles(updated);
        AppUser saved = users.save(user);
        audit.record("USER", saved.getUsername(), "USER_ROLES_UPDATED", oldRoles, updated.stream().map(Role::getName).toList().toString(), "Admin role modification", "admin-service");
        return authService.toDto(saved);
    }

    @PutMapping("/roles/{roleId}/permissions")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    Role updateRolePermissions(@PathVariable UUID roleId, @RequestBody UpdatePermissionsRequest req) {
        Role role = roles.findById(roleId).orElseThrow();
        String oldPerms = role.getPermissions().stream().map(Permission::getName).toList().toString();
        Set<Permission> updated = new HashSet<>();
        if (req.permissionNames() != null) {
            for (String pName : req.permissionNames()) {
                permissions.findByName(pName).ifPresent(updated::add);
            }
        }
        role.setPermissions(updated);
        Role saved = roles.save(role);
        audit.record("ROLE", saved.getName(), "ROLE_PERMISSIONS_UPDATED", oldPerms, updated.stream().map(Permission::getName).toList().toString(), "Admin matrix update", "admin-service");
        return saved;
    }

    public record CreateUserRequest(String username, String password, String displayName, List<String> roleNames) {}
    public record UpdateRolesRequest(List<String> roleNames) {}
    public record UpdatePermissionsRequest(List<String> permissionNames) {}
}
