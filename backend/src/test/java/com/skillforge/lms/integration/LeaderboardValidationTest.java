package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LeaderboardValidationTest extends ApiIntegrationTestBase {

    @Test
    void nonNumericGroupIdReturnsBadRequestNotServerError() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        ResponseEntity<JsonNode> bad = rest.exchange("/api/leaderboard?groupId=abc&sortBy=level",
                HttpMethod.GET, json(null, instructor.token()), JsonNode.class);
        assertThat(bad.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void missingGroupIdReturnsAllStudents() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        ResponseEntity<JsonNode> ok = rest.exchange("/api/leaderboard?sortBy=level",
                HttpMethod.GET, json(null, instructor.token()), JsonNode.class);
        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().path("content").isArray()).isTrue();
    }
}
