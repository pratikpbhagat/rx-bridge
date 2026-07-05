package com.rxbridge.dispensing.security;

import jakarta.persistence.EntityManager;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Applies the current authenticated actor's role/id as Postgres session-local
 * GUCs (`app.current_role`, `app.current_actor_id`) so RLS policies can enforce
 * access at the DB layer as a backstop behind Spring Security's checks.
 *
 * Must be called as the first statement inside an active @Transactional method
 * (set_config(..., true) is transaction-local — it only sticks for the
 * lifetime of the single physical connection/transaction it's set on).
 */
@Component
public class RlsSessionConfigurer {

    private final EntityManager entityManager;

    public RlsSessionConfigurer(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void applyForCurrentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String role = "ANONYMOUS";
        String actorId = "00000000-0000-0000-0000-000000000000";
        // AnonymousAuthenticationToken (principal = literal string
        // "anonymousUser") is "authenticated" per Spring Security but must
        // be treated the same as no-auth here, not fed into a UUID cast.
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            actorId = String.valueOf(auth.getPrincipal());
            role = auth.getAuthorities().stream()
                    .findFirst()
                    .map(GrantedAuthority::getAuthority)
                    .map(a -> a.replace("ROLE_", ""))
                    .orElse("ANONYMOUS");
        }
        entityManager.createNativeQuery("SELECT set_config('app.current_role', ?1, true)")
                .setParameter(1, role)
                .getSingleResult();
        entityManager.createNativeQuery("SELECT set_config('app.current_actor_id', ?1, true)")
                .setParameter(1, actorId)
                .getSingleResult();
    }
}
