package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuthApiIntegrationTest extends ApiIntegrationTestBase {
    @Test
    void instructorRegistrationRequiresAValidInviteCode() {
        String email = "invite-" + UUID.randomUUID() + "@example.test";
        Map<String, Object> request = Map.of(
                "email", email,
                "password", "SecureTestPassword1!",
                "firstName", "Test",
                "lastName", "Instructor",
                "role", UserRole.ROLE_INSTRUCTOR.name());

        ResponseEntity<JsonNode> missingCode = rest.postForEntity(
                "/api/auth/register", request, JsonNode.class);
        assertThat(missingCode.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        Map<String, Object> requestWithWrongCode = new HashMap<>(request);
        requestWithWrongCode.put("instructorInviteCode", "incorrect");
        ResponseEntity<JsonNode> wrongCode = rest.postForEntity(
                "/api/auth/register", requestWithWrongCode, JsonNode.class);
        assertThat(wrongCode.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void registrationLoginAndAuthenticatedMeWorkAndSwaggerIsPublic() {
        AuthResponse registered = register(UserRole.ROLE_STUDENT);
        assertThat(registered).isNotNull();
        assertThat(registered.user().profile().level()).isEqualTo(1);

        ResponseEntity<JsonNode> me = rest.getForEntity("/api/auth/me", JsonNode.class);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<JsonNode> authenticatedMe = rest.exchange(
                "/api/auth/me", org.springframework.http.HttpMethod.GET,
                json(null, registered.token()), JsonNode.class);
        assertThat(authenticatedMe.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(authenticatedMe).path("email").asText()).isEqualTo(registered.user().email());

        ResponseEntity<JsonNode> login = rest.postForEntity("/api/auth/login",
                java.util.Map.of("email", registered.user().email(), "password", "SecureTestPassword1!"),
                JsonNode.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(login).path("token").asText()).isNotBlank();

        ResponseEntity<JsonNode> apiDocs = rest.getForEntity("/v3/api-docs", JsonNode.class);
        assertThat(apiDocs.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode docsBody = responseBody(apiDocs);
        assertThat(docsBody.path("paths").has("/api/auth/register")).isTrue();
        assertThat(docsBody.path("paths").path("/api/auth/register")
                .path("post").has("security")).isFalse();
        assertThat(docsBody.path("paths").path("/api/auth/me")
                .path("get").path("security").isArray()).isTrue();
        assertThat(rest.getForEntity("/swagger-ui.html", String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> invalidLogin = rest.postForEntity("/api/auth/login",
                java.util.Map.of("email", registered.user().email(), "password", "incorrect"),
                JsonNode.class);
        assertThat(invalidLogin.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
