package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AssignmentDetailStatusTest extends ApiIntegrationTestBase {

    @Test
    void detailReportsLatestSubmissionStatus() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);

        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "DS-" + System.nanoTime(), "title", "Detail Status",
                        "semester", "Fall 2026"), instructor.token()), JsonNode.class);
        enrollStudent(course.path("id").asLong(), student, instructor);
        JsonNode assignment = rest.postForObject("/api/assignments",
                json(Map.of("courseId", course.path("id").asLong(), "title", "Detail Lab",
                        "maxXp", 200), instructor.token()), JsonNode.class);

        // No submission yet -> status is null.
        ResponseEntity<JsonNode> empty = rest.exchange("/api/assignments/" + assignment.path("id").asLong(),
                HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(empty.getStatusCode().value()).isEqualTo(200);
        assertThat(responseBody(empty).path("submissionStatus").isNull()).isTrue();
        assertThat(responseBody(empty).path("submissions").isEmpty()).isTrue();

        // Submit -> PENDING.
        rest.postForObject("/api/submissions",
                json(Map.of("assignmentId", assignment.path("id").asLong(),
                        "studentComment", "https://github.com/x/y"), student.token()), JsonNode.class);
        ResponseEntity<JsonNode> pending = rest.exchange("/api/assignments/" + assignment.path("id").asLong(),
                HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(responseBody(pending).path("submissionStatus").asText()).isEqualTo("PENDING");
        assertThat(responseBody(pending).path("submissions").size()).isEqualTo(1);

        // Grade -> GRADED reflected on detail too.
        JsonNode sub = responseBody(pending).path("submissions").get(0);
        rest.exchange("/api/submissions/" + sub.path("id").asLong() + "/grade",
                HttpMethod.PUT,
                json(Map.of("grade", 90, "xpAwarded", 200, "status", "GRADED",
                        "instructorFeedback", "Nice"), instructor.token()),
                JsonNode.class);
        ResponseEntity<JsonNode> graded = rest.exchange("/api/assignments/" + assignment.path("id").asLong(),
                HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(responseBody(graded).path("submissionStatus").asText()).isEqualTo("GRADED");
    }
}