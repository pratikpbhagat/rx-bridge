package com.rxbridge.patient.security;

import jakarta.persistence.EntityManager;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Applies the current actor's role/id as Postgres session-local GUCs
 * (`app.current_role`, `app.current_actor_id`) so RLS policies enforce access
 * at the DB layer as a backstop behind Spring Security's checks.
 *
 * Must be called as the first statement inside an active @Transactional
 * method — set_config(..., true) is transaction-local.
 */
@Component
public class RlsSessionConfigurer {

    private final EntityManager entityManager;

    /**
     * True while a background/webhook-triggered code path (e.g. Stripe's
     * invoice.payment_succeeded -> recurring cycle generation) is running.
     * There is no HTTP-authenticated actor in that case, but nested service
     * calls each call applyForCurrentActor() again as their first statement —
     * without this flag, that would clobber the SYSTEM role back to
     * ANONYMOUS partway through a single logical operation.
     */
    private final ThreadLocal<Boolean> systemContext = ThreadLocal.withInitial(() -> false);

    public RlsSessionConfigurer(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public <T> T runAsSystem(java.util.function.Supplier<T> action) {
        systemContext.set(true);
        try {
            return action.get();
        } finally {
            systemContext.remove();
        }
    }

    public void applyForCurrentActor() {
        String role;
        String actorId;
        if (systemContext.get()) {
            role = "SYSTEM";
            // Must stay a valid UUID: RLS policies unconditionally cast
            // current_actor_id::uuid in their PATIENT branch, and Postgres
            // does not guarantee OR short-circuit order, so a non-UUID
            // sentinel here can throw even when the SYSTEM/role branch alone
            // would already grant access.
            actorId = "00000000-0000-0000-0000-000000000001";
        } else {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            role = "ANONYMOUS";
            actorId = "00000000-0000-0000-0000-000000000000";
            // Spring Security's AnonymousAuthenticationFilter installs an
            // AnonymousAuthenticationToken (principal = literal string
            // "anonymousUser") for every unauthenticated request — it IS
            // "authenticated" from Spring Security's point of view, so this
            // must be excluded explicitly or its principal string gets fed
            // into a ::uuid cast in the RLS policies and blows up.
            if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
                actorId = String.valueOf(auth.getPrincipal());
                role = auth.getAuthorities().stream()
                        .findFirst()
                        .map(GrantedAuthority::getAuthority)
                        .map(a -> a.replace("ROLE_", ""))
                        .orElse("ANONYMOUS");
            }
        }
        entityManager.createNativeQuery("SELECT set_config('app.current_role', ?1, true)")
                .setParameter(1, role)
                .getSingleResult();
        entityManager.createNativeQuery("SELECT set_config('app.current_actor_id', ?1, true)")
                .setParameter(1, actorId)
                .getSingleResult();
    }
}
