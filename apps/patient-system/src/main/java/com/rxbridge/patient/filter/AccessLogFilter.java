package com.rxbridge.patient.filter;

import com.rxbridge.patient.domain.AccessLogEntry;
import com.rxbridge.patient.repository.AccessLogRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Session/access logging, kept separate from the business audit_log per
 * Section 5 — who accessed what, from where, regardless of whether the
 * request mutated anything. Order(100) places it inside Spring Security's
 * FilterChainProxy (order ~ -100) so the SecurityContext is still populated
 * when this filter's post-request logging runs.
 */
@Component
@Order(100)
public class AccessLogFilter extends OncePerRequestFilter {

    private final AccessLogRepository accessLogRepository;

    public AccessLogFilter(AccessLogRepository accessLogRepository) {
        this.accessLogRepository = accessLogRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        filterChain.doFilter(request, response);

        String uri = request.getRequestURI();
        if (uri.startsWith("/swagger-ui") || uri.startsWith("/v3/api-docs")) {
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        AccessLogEntry entry = new AccessLogEntry();
        if (auth != null && auth.isAuthenticated()) {
            entry.setActorId(String.valueOf(auth.getPrincipal()));
            entry.setActorRole(auth.getAuthorities().stream().findFirst().map(Object::toString).orElse(null));
        }
        entry.setMethod(request.getMethod());
        entry.setPath(uri);
        entry.setStatusCode(response.getStatus());
        entry.setIpAddress(request.getRemoteAddr());
        accessLogRepository.save(entry);
    }
}
