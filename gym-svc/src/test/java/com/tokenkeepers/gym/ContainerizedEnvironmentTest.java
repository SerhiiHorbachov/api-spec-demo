package com.tokenkeepers.gym;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import org.wiremock.integrations.testcontainers.WireMockContainer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Base class for integration tests: the full gym-svc (real HTTP on a random port) with
 *
 *   Postgres  -> Testcontainer, wired in by @ServiceConnection (Flyway runs the real migrations)
 *   WireMock  -> Testcontainer in place of analytics-svc,
 *                stubs = src/test/resources/wiremock/mappings/*.json
 *
 * Singleton containers: started once per JVM in the static block, shared by every subclass, and
 * removed by Testcontainers (Ryuk) when the JVM exits. Deliberately NOT @Testcontainers/@Container:
 * those would restart the containers for every test class, the ports would change, and Spring could
 * not reuse its cached application context. Same ports -> same context -> fast test suite.
 *
 * Subclasses must not add their own @DynamicPropertySource / @MockitoBean etc. unless they accept
 * a separate (slower) Spring context.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
public abstract class ContainerizedEnvironmentTest {

    @ServiceConnection
    protected static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    protected static final WireMockContainer analytics = new WireMockContainer("wiremock/wiremock:3.13.2")
            .withCopyFileToContainer(
                    MountableFile.forClasspathResource("wiremock/mappings"),
                    "/home/wiremock/mappings");

    static {
        postgres.start();
        analytics.start();
    }

    @DynamicPropertySource
    static void analyticsUrl(DynamicPropertyRegistry registry) {
        registry.add("analytics.base-url", analytics::getBaseUrl);
    }

    /** HTTP client bound to the running gym-svc */
    @Autowired
    protected RestTestClient rest;

    protected static String readResource(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
