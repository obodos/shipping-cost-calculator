package com.example.shipping.security;

import com.example.shipping.service.ApiKeyService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

@Configuration
@EnableConfigurationProperties(ApiKeyProperties.class)
class SecurityConfig {

    private static final String[] PUBLIC_DOCUMENTATION_PATHS =
            {"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"};

    private static final String UNAUTHORIZED_BODY =
            "{\"error\":\"Unauthorized\",\"message\":\"A valid API key is required\"}";
    private static final String FORBIDDEN_BODY =
            "{\"error\":\"Forbidden\",\"message\":\"This API key does not have access to this resource\"}";

    @Bean
    ApiKeyService apiKeyService(ApiKeyProperties keys) {
        return new ApiKeyService(keys.keys());
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ApiKeyService apiKeyService) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_DOCUMENTATION_PATHS).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new ApiKeyAuthenticationFilter(apiKeyService),
                        UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, ex) ->
                                writeJson(response, 401, UNAUTHORIZED_BODY))
                        .accessDeniedHandler((request, response, ex) ->
                                writeJson(response, 403, FORBIDDEN_BODY)))
                .build();
    }

    private static void writeJson(HttpServletResponse response, int status, String body)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(body);
    }
}
