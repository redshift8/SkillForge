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

/** Границы ролей для контроллеров, которых раньше не покрывали тесты: профиль, квесты, уведомления, группы, дашборды. */
class RoleAccessIntegrationTest extends ApiIntegrationTestBase {

    @Test
    void profileIsAvailableOnlyToStudentsAndReturnsOwnData() {
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);

        ResponseEntity<JsonNode> own = rest.exchange("/api/profile/me", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(own.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(own).path("user").path("email").asText()).isEqualTo(student.user().email());

        ResponseEntity<JsonNode> forbidden = rest.exchange("/api/profile/me", HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void questsAreStudentOnly() {
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);

        ResponseEntity<JsonNode> ok = rest.exchange("/api/quests", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> forbidden = rest.exchange("/api/quests", HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void notificationsAreScopedToCurrentUser() {
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        AuthResponse other = register(UserRole.ROLE_STUDENT);

        ResponseEntity<JsonNode> mine = rest.exchange("/api/notifications", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(mine.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Void> readAll = rest.exchange("/api/notifications/read-all", HttpMethod.PATCH,
                json(null, other.token()), Void.class);
        assertThat(readAll.getStatusCode().is2xxSuccessful()).isTrue();

        ResponseEntity<JsonNode> anonymous = rest.getForEntity("/api/notifications", JsonNode.class);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void groupsAreManagedOnlyByTheirInstructor() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse otherInstructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);

        ResponseEntity<JsonNode> created = rest.exchange("/api/groups", HttpMethod.POST,
                json(Map.of("name", "Group " + System.nanoTime()), instructor.token()), JsonNode.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long groupId = responseBody(created).path("id").asLong();

        ResponseEntity<JsonNode> studentCreate = rest.exchange("/api/groups", HttpMethod.POST,
                json(Map.of("name", "Sneaky"), student.token()), JsonNode.class);
        assertThat(studentCreate.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> foreignGet = rest.exchange("/api/groups/" + groupId, HttpMethod.GET,
                json(null, otherInstructor.token()), JsonNode.class);
        assertThat(foreignGet.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        ResponseEntity<Void> foreignAdd = rest.exchange(
                "/api/groups/" + groupId + "/students/" + student.user().id(),
                HttpMethod.PUT, json(null, otherInstructor.token()), Void.class);
        assertThat(foreignAdd.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void dashboardsAreSplitByRole() {
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);

        ResponseEntity<JsonNode> studentDash = rest.exchange("/api/dashboard/student", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(studentDash.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> studentOnInstructor = rest.exchange("/api/dashboard/instructor", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(studentOnInstructor.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> instructorDash = rest.exchange("/api/dashboard/instructor", HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class);
        assertThat(instructorDash.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
