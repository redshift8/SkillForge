package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.UserRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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

    static final String TEST_INVITE_CODE = "test-instructor-invite";
    static final String TEST_INVITE_HASH = new BCryptPasswordEncoder().encode(TEST_INVITE_CODE);

    @DynamicPropertySource
    static void instructorInviteCodeHash(DynamicPropertyRegistry registry) {
        // AuthService принимает только bcrypt-хэш кода приглашения
        registry.add("skillforge.auth.instructor-invite-code-hash", () -> TEST_INVITE_HASH);
    }

    protected String instructorInviteCodeHash() {
        return TEST_INVITE_HASH;
    }

    /** Записывает студента на курс от имени инструктора (без проверки ответа: тест упадёт сам, если запись не прошла). */
    protected void enrollStudent(long courseId, AuthResponse student, AuthResponse instructor) {
        rest.exchange("/api/courses/" + courseId + "/students/" + student.user().id(),
                HttpMethod.PUT, json(null, instructor.token()), Void.class);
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
            request.put("instructorInviteCode", TEST_INVITE_CODE);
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
