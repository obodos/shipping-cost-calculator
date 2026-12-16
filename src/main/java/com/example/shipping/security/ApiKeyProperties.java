package com.example.shipping.security;

import com.example.shipping.model.ApiKey;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * The keys under {@code api.keys}. A blank key is allowed and never authenticates;
 * two entries sharing a key stop the application from starting.
 */
@ConfigurationProperties("api")
record ApiKeyProperties(List<ApiKey> keys) {

    ApiKeyProperties {
        keys = keys == null ? List.of() : List.copyOf(keys);
        long usable = keys.stream().filter(ApiKeyProperties::isSet).count();
        long distinct = keys.stream().filter(ApiKeyProperties::isSet).map(ApiKey::key).distinct().count();
        if (distinct < usable) {
            throw new IllegalArgumentException("api.keys entries must not share a key");
        }
    }

    private static boolean isSet(ApiKey apiKey) {
        return apiKey.key() != null && !apiKey.key().isBlank();
    }
}
