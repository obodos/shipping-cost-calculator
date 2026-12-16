package com.example.shipping.service;

import com.example.shipping.model.ApiKey;
import com.example.shipping.model.Role;

import java.util.List;
import java.util.Optional;

public class ApiKeyService {

    private final List<ApiKey> keys;

    public ApiKeyService(List<ApiKey> keys) {
        this.keys = List.copyOf(keys);
    }

    public Optional<Role> roleFor(String presentedKey) {
        if (presentedKey == null || presentedKey.isBlank()) {
            return Optional.empty();
        }
        return keys.stream()
                .filter(apiKey -> presentedKey.equals(apiKey.key()))
                .findFirst()
                .map(ApiKey::role);
    }
}
