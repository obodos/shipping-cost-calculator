package com.example.shipping.service;

import com.example.shipping.model.ApiKey;
import com.example.shipping.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyServiceTest {

    private final ApiKeyService service = new ApiKeyService(List.of(
            new ApiKey("configured-user-key", Role.USER),
            new ApiKey("configured-admin-key", Role.ADMIN)));

    @Test
    @DisplayName("The one where the key configured for USER authenticates as USER")
    void configuredUserKeyHasUserRole() {
        assertThat(service.roleFor("configured-user-key")).contains(Role.USER);
    }

    @Test
    @DisplayName("The one where an unknown key gets no role")
    void unknownKeyHasNoRole() {
        assertThat(service.roleFor("not-a-real-key")).isEmpty();
    }

    @Test
    @DisplayName("The one where the key configured for ADMIN authenticates as ADMIN")
    void configuredAdminKeyHasAdminRole() {
        assertThat(service.roleFor("configured-admin-key")).contains(Role.ADMIN);
    }

    @ParameterizedTest(name = "The one where a blank key '{0}' gets no role, even if it is the configured key")
    @ValueSource(strings = {"", "   "})
    void blankKeyHasNoRole(String blankKey) {
        ApiKeyService misconfigured = new ApiKeyService(List.of(new ApiKey(blankKey, Role.USER)));

        assertThat(misconfigured.roleFor(blankKey)).isEmpty();
    }

    @Test
    @DisplayName("The one where a missing key gets no role")
    void missingKeyHasNoRole() {
        assertThat(service.roleFor(null)).isEmpty();
    }
}
