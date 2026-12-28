package com.devsync;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Base class for Spring Boot integration tests.
 * Uses:
 * - @ActiveProfiles("test"): loads application-test.yml (embedded Mongo +
 * in-memory cache)
 * - @SpringBootTest(webEnvironment = RANDOM_PORT): full Spring context with
 * real HTTP server
 * - Flapdoodle embedded MongoDB: auto-configured when on classpath + test
 * profile active
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @LocalServerPort
    protected int port;

    protected String baseUrl() {
        return "http://localhost:" + port;
    }

    protected String apiUrl(String path) {
        return baseUrl() + path;
    }
}
