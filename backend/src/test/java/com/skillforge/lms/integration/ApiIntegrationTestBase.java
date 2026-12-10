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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = "skillforge.auth.instructor-invite-code=test-instructor-invite")
public abstract class ApiIntegrationTestBase {
    @Autowired
    protected TestRestTemplate rest;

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
