package com.actionx.auth.service;

import com.actionx.auth.domain.AppUser;
import com.actionx.auth.dto.LoginRequest;
import com.actionx.auth.dto.LoginResponse;
import com.actionx.auth.dto.UserDto;
import com.actionx.auth.repository.UserRepository;
import com.actionx.auth.security.JwtService;
import com.actionx.common.api.BusinessException;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository users;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService, UserRepository users) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.users = users;
    }

    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        AppUser user = users.findByUsername(request.username())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_LOGIN", "Invalid credentials"));
        String token = jwtService.generate(user);
        UserDto dto = toDto(user);
        return new LoginResponse(token, jwtService.expiresAt(token), dto.username(), dto.displayName(), dto.roles(), dto.permissions());
    }

    public UserDto toDto(AppUser user) {
        Set<String> roles = user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toSet());
        Set<String> permissions = user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(permission -> permission.getName())
                .collect(Collectors.toSet());
        return new UserDto(user.getId(), user.getUsername(), user.getDisplayName(), user.isEnabled(), roles, permissions);
    }
}
