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
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Custom Authentication Entry Point.
 * Logs unauthenticated attempts to protected endpoints and returns structured JSON errors.
 */
@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private static final Logger log = LoggerFactory.getLogger(CustomAuthenticationEntryPoint.class);
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException, ServletException {
        String authHeader = request.getHeader("Authorization");
        String origin = request.getHeader("Origin");
        
        log.warn("[SECURITY 401] Unauthenticated request to [{}] {} from IP {} (Origin: {}, AuthHeader: {}, Error: {})",
                request.getMethod(),
                request.getRequestURI(),
                request.getRemoteAddr(),
                origin != null ? origin : "None",
                authHeader != null ? (authHeader.startsWith("Bearer ") ? "Bearer <token>" : "Invalid Format") : "Missing",
                authException.getMessage());

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        ApiError apiError = new ApiError(
                Instant.now(),
                HttpStatus.UNAUTHORIZED.value(),
                "UNAUTHORIZED",
                "Authentication is required to access this resource: " + authException.getMessage(),
                List.of("Method: " + request.getMethod(), "Path: " + request.getRequestURI()),
                MDC.get("correlationId")
        );

        response.getWriter().write(mapper.writeValueAsString(apiError));
    }
}
