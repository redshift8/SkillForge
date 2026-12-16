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

class CourseAssignmentApiIntegrationTest extends ApiIntegrationTestBase {
    @Test
    void instructorCreatesCourseAndAssignmentAndStudentCanReadThem() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        ResponseEntity<JsonNode> course = rest.postForEntity("/api/courses",
                json(Map.of("code", "CS-" + System.nanoTime(), "title", "Java Foundations",
                        "description", "Core Java", "semester", "Fall 2026"), instructor.token()),
                JsonNode.class);
        assertThat(course.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long courseId = responseBody(course).path("id").asLong();

        AuthResponse student = register(UserRole.ROLE_STUDENT);
        enrollStudent(courseId, student, instructor);
        ResponseEntity<JsonNode> assignment = rest.postForEntity("/api/assignments",
                json(Map.of("courseId", courseId, "title", "REST Lab",
                        "description", "Create a REST API", "checklist", "Controller, service",
                        "maxXp", 500), instructor.token()),
                JsonNode.class);
        assertThat(assignment.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<JsonNode> assignments = rest.exchange(
                "/api/assignments?courseId=" + courseId, HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(assignments.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode assignmentsBody = responseBody(assignments);
        // GET /api/assignments returns a Spring Page, not a bare array.
        assertThat(assignmentsBody.path("content").isArray()).isTrue();
        assertThat(assignmentsBody.path("content").get(0).path("title").asText()).isEqualTo("REST Lab");
        assertThat(assignmentsBody.path("totalElements").asLong()).isEqualTo(1);

        ResponseEntity<JsonNode> group = rest.postForEntity("/api/groups",
                json(Map.of("name", "Backend Group"), instructor.token()), JsonNode.class);
        assertThat(group.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long groupId = responseBody(group).path("id").asLong();
        ResponseEntity<JsonNode> groupDetail = rest.exchange(
                "/api/groups/" + groupId, HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class);
        assertThat(groupDetail.getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<JsonNode> membership = rest.exchange(
                "/api/groups/" + groupId + "/students/" + student.user().id(), HttpMethod.PUT,
                json(Map.of(), instructor.token()), JsonNode.class);
        assertThat(membership.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> instructorDashboard = rest.exchange(
                "/api/dashboard/instructor", HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class);
        assertThat(instructorDashboard.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(instructorDashboard).path("groups").get(0).path("id").asLong())
                .isEqualTo(groupId);
        ResponseEntity<JsonNode> studentDashboard = rest.exchange(
                "/api/dashboard/student", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(studentDashboard.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> leaderboard = rest.exchange(
                "/api/leaderboard?groupId=" + groupId + "&sortBy=level", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(leaderboard.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode leaderboardBody = responseBody(leaderboard);
        // GET /api/leaderboard returns a Spring Page, not a bare array.
        assertThat(leaderboardBody.path("content")).hasSize(1);
        assertThat(leaderboardBody.path("content").get(0).path("studentId").asLong())
                .isEqualTo(student.user().id());

        ResponseEntity<JsonNode> forbidden = rest.exchange("/api/courses", HttpMethod.POST,
                json(Map.of("code", "NO-" + System.nanoTime(), "title", "Forbidden"), student.token()),
                JsonNode.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
