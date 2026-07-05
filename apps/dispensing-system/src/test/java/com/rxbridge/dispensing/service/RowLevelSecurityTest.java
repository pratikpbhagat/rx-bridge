package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.AbstractIntegrationTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Confirms the RLS policies from V1__init_schema.sql are actually enforced at
 * the DB layer, independent of the application's own role checks — the
 * "backstop" the architecture doc calls for.
 */
class RowLevelSecurityTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    @Transactional
    void unauthorizedRoleCannotSeeInventoryRows() {
        setRole("PATIENT"); // patient-side role has no business touching dispensing data
        long count = ((Number) entityManager.createNativeQuery("SELECT count(*) FROM inventory").getSingleResult()).longValue();
        assertThat(count).isZero();
    }

    @Test
    @Transactional
    void dispenserRoleCanSeeInventoryRows() {
        setRole("DISPENSER");
        long count = ((Number) entityManager.createNativeQuery("SELECT count(*) FROM inventory").getSingleResult()).longValue();
        assertThat(count).isGreaterThan(0); // seeded by V2__seed_demo_data.sql
    }

    private void setRole(String role) {
        entityManager.createNativeQuery("SELECT set_config('app.current_role', ?1, true)")
                .setParameter(1, role)
                .getSingleResult();
    }
}
