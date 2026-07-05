package com.rxbridge.dispensing;

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class AbstractIntegrationTest {

    // dispensing_app (the container's bootstrap POSTGRES_USER) is a
    // superuser and unconditionally bypasses RLS — FORCE ROW LEVEL SECURITY
    // has no effect on it, and Postgres won't let it strip its own
    // SUPERUSER bit either. The init script creates a separate, ordinary
    // role that Flyway/the app connect as instead, so RLS is actually
    // exercised. See infra/dispensing-db-init/01-create-runtime-role.sh for
    // the same fix applied to the real docker-compose deployment.
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16"))
                    .withDatabaseName("dispensing_db_test")
                    .withUsername("dispensing_app")
                    .withPassword("dispensing_pw")
                    .withInitScript("init-test-role.sql");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "dispensing_test_runtime");
        registry.add("spring.datasource.password", () -> "dispensing_pw");
    }
}
