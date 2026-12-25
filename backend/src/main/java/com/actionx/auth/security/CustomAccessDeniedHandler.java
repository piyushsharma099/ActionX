package com.actionx.auth.security;

import com.actionx.common.api.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Custom Access Denied Handler.
 * Logs permission/role authorization failures for authenticated requests and returns structured JSON errors.
 */
@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {
    private static final Logger log = LoggerFactory.getLogger(CustomAccessDeniedHandler.class);
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException, ServletException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = (auth != null && auth.isAuthenticated()) ? auth.getName() : "anonymousUser";
        String authorities = (auth != null && auth.isAuthenticated()) ? auth.getAuthorities().toString() : "[]";
        String origin = request.getHeader("Origin");

        log.warn("[SECURITY 403] Access DENIED for user '{}' with authorities {} attempting [{}] {} (Origin: {}, Error: {})",
                username,
                authorities,
                request.getMethod(),
                request.getRequestURI(),
                origin != null ? origin : "None",
                accessDeniedException.getMessage());

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        ApiError apiError = new ApiError(
                Instant.now(),
                HttpStatus.FORBIDDEN.value(),
                "ACCESS_DENIED",
                "You do not have permission to perform action on " + request.getRequestURI(),
                List.of("User: " + username, "Authorities: " + authorities, "Method: " + request.getMethod()),
                MDC.get("correlationId")
        );

        response.getWriter().write(mapper.writeValueAsString(apiError));
    }
}
