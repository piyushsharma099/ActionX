package com.actionx.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final ActionXUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, ActionXUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null) {
            log.debug("[JWT] No Authorization header for [{}] {}", request.getMethod(), request.getRequestURI());
            chain.doFilter(request, response);
            return;
        }

        if (!header.startsWith("Bearer ")) {
            log.warn("[JWT 401/403] Authorization header does not start with 'Bearer ' for [{}] {}: {}",
                    request.getMethod(), request.getRequestURI(), header);
            chain.doFilter(request, response);
            return;
        }

        try {
            String token = header.substring(7);
            String username = jwtService.username(token);
            UserDetails details = userDetailsService.loadUserByUsername(username);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            log.info("[JWT AUTH SUCCESS] Authenticated user '{}' with authorities {} for [{}] {}",
                    username, details.getAuthorities(), request.getMethod(), request.getRequestURI());
        } catch (Exception ex) {
            log.warn("[JWT AUTH FAILURE] Token authentication failed for [{}] {}: {} - {}",
                    request.getMethod(), request.getRequestURI(), ex.getClass().getSimpleName(), ex.getMessage());
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }
}

