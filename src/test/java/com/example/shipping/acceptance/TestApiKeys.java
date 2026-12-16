package com.example.shipping.acceptance;

/** The keys configured in the test config/application.properties, for tests that call the secured API. */
final class TestApiKeys {

    static final String HEADER = "X-API-Key";
    static final String USER = "test-user-key";
    static final String ADMIN = "test-admin-key";

    private TestApiKeys() {
    }
}
