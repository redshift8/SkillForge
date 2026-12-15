package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.UserRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class ApiIntegrationTestBase {
    @Autowired
    protected TestRestTemplate rest;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void instructorInviteCodeHash(DynamicPropertyRegistry registry) {
        // Use plain text for tests - AuthService supports both plain text and bcrypt hash
        registry.add("skillforge.auth.instructor-invite-code-hash", () -> "test-instructor-invite");
    }

    protected String instructorInviteCodeHash() {
        return passwordEncoder.encode("test-instructor-invite");
    }

    protected AuthResponse register(UserRole role) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> request = new HashMap<>(Map.of(
                "email", role.name().toLowerCase() + "-" + suffix + "@example.test",
                "password", "SecureTestPassword1!",
                "firstName", "Test",
                "lastName", role.name(),
                "role", role.name()));
        if (role == UserRole.ROLE_INSTRUCTOR) {
            request.put("instructorInviteCode", "test-instructor-invite");
        }
        return Objects.requireNonNull(
                rest.postForObject("/api/auth/register", request, AuthResponse.class),
                "Registration should return an authentication response");
    }

    protected HttpHeaders bearer(@NonNull String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    protected HttpEntity<?> json(Object body, String token) {
        return new HttpEntity<>(body, bearer(Objects.requireNonNull(token, "Token is required")));
    }

    protected JsonNode responseBody(ResponseEntity<JsonNode> response) {
        return Objects.requireNonNull(response.getBody(), "HTTP response body must not be empty");
    }
}
