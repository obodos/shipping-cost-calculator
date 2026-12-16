package com.example.shipping.security;

import com.example.shipping.model.ApiKey;
import com.example.shipping.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiKeyPropertiesTest {

    @Test
    @DisplayName("The one where no keys are supplied and both blank entries are accepted")
    void blankKeysAreAccepted() {
        assertThatCode(() -> properties("", "")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("The one where identical USER and ADMIN keys are rejected at startup")
    void identicalKeysAreRejected() {
        assertThatThrownBy(() -> properties("same-key", "same-key"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("api.keys entries must not share a key");
    }

    private static ApiKeyProperties properties(String userKey, String adminKey) {
        return new ApiKeyProperties(List.of(new ApiKey(userKey, Role.USER), new ApiKey(adminKey, Role.ADMIN)));
    }
}
