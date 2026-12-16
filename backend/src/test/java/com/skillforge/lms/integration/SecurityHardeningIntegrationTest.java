package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Регрессионные тесты безопасности: тип JWT и маскировка скрытых тестов. */
class SecurityHardeningIntegrationTest extends ApiIntegrationTestBase {

    @Test
    void refreshTokenIsNotAcceptedAsBearer() {
        AuthResponse student = register(UserRole.ROLE_STUDENT);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(student.refreshToken());
        ResponseEntity<JsonNode> me = rest.exchange("/api/auth/me", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);

        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<JsonNode> meWithAccess = rest.exchange("/api/auth/me", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(meWithAccess.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void hiddenTestCaseOutputIsMaskedForStudentsButVisibleToInstructor() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        ResponseEntity<JsonNode> course = rest.exchange("/api/courses", HttpMethod.POST,
                json(Map.of("code", "SEC-" + System.nanoTime(), "title", "Security course"), instructor.token()),
                JsonNode.class);
        assertThat(course.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        Map<String, Object> assignmentBody = new HashMap<>();
        assignmentBody.put("courseId", responseBody(course).path("id").asLong());
        assignmentBody.put("title", "Hidden tests lab");
        assignmentBody.put("maxXp", 100);
        enrollStudent(responseBody(course).path("id").asLong(), student, instructor);
        ResponseEntity<JsonNode> assignment = rest.exchange("/api/assignments", HttpMethod.POST,
                json(assignmentBody, instructor.token()), JsonNode.class);
        assertThat(assignment.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long assignmentId = responseBody(assignment).path("id").asLong();

        Map<String, Object> config = Map.of(
                "starterCode", "public class Main { public static void main(String[] a) {} }",
                "testCases", List.of(
                        Map.of("inputData", "1", "expectedOutput", "open-answer", "orderIndex", 0, "isHidden", false),
                        Map.of("inputData", "2", "expectedOutput", "SECRET-ANSWER", "orderIndex", 1, "isHidden", true)));
        ResponseEntity<JsonNode> update = rest.exchange("/api/assignments/" + assignmentId + "/tests",
                HttpMethod.PUT, json(config, instructor.token()), JsonNode.class);
        assertThat(update.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Инструктор-владелец видит и скрытый тест целиком
        JsonNode instructorDetail = rest.exchange("/api/assignments/" + assignmentId, HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class).getBody();
        assertThat(instructorDetail).isNotNull();
        JsonNode instructorTests = instructorDetail.path("testCases");
        assertThat(instructorTests).hasSize(2);
        assertThat(instructorTests.get(1).path("expectedOutput").asText()).isEqualTo("SECRET-ANSWER");
        assertThat(instructorTests.get(1).path("inputData").asText()).isEqualTo("2");

        // Студент видит открытый тест, но у скрытого expected/input замаскированы
        ResponseEntity<JsonNode> studentResponse = rest.exchange("/api/assignments/" + assignmentId,
                HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(studentResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode studentTests = responseBody(studentResponse).path("testCases");
        assertThat(studentTests).hasSize(2);
        assertThat(studentTests.get(0).path("expectedOutput").asText()).isEqualTo("open-answer");
        assertThat(studentTests.get(1).path("isHidden").asBoolean()).isTrue();
        assertThat(studentTests.get(1).path("expectedOutput").isNull()).isTrue();
        assertThat(studentTests.get(1).path("inputData").isNull()).isTrue();
        assertThat(responseBody(studentResponse).toString()).doesNotContain("SECRET-ANSWER");
    }
}
