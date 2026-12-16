package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AdminApiIntegrationTest extends ApiIntegrationTestBase {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private AuthResponse admin() {
        String email = "admin-" + System.nanoTime() + "@test";
        User admin = userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode("Passw0rd!123"))
                .firstName("Adm").lastName("In")
                .role(UserRole.ROLE_ADMIN).build());
        return rest.postForObject("/api/auth/login",
                Map.of("email", email, "password", "Passw0rd!123"), AuthResponse.class);
    }

    @Test
    void adminCannotSelfRegister() {
        ResponseEntity<String> res = rest.postForEntity("/api/auth/register",
                Map.of("email", "hack@" + System.nanoTime() + ".test",
                        "password", "Passw0rd!123", "firstName", "X", "lastName", "Y",
                        "role", "ROLE_ADMIN"), String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void nonAdminGetsForbiddenOnAdminEndpoints() {
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        ResponseEntity<JsonNode> res = rest.exchange("/api/admin/users", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminCanListUsersChangeRoleAndDelete() {
        AuthResponse admin = admin();
        AuthResponse target = register(UserRole.ROLE_STUDENT);

        // list includes the new student
        ResponseEntity<JsonNode> list = rest.exchange("/api/admin/users", HttpMethod.GET,
                json(null, admin.token()), JsonNode.class);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(list.getBody().size()).isGreaterThanOrEqualTo(2);

        // change student -> instructor
        ResponseEntity<JsonNode> changed = rest.exchange(
                "/api/admin/users/" + target.user().id() + "/role", HttpMethod.PUT,
                json(Map.of("role", "INSTRUCTOR"), admin.token()), JsonNode.class);
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(changed.getBody().path("role").asText()).isEqualTo("INSTRUCTOR");

        // create an admin via admin endpoint
        ResponseEntity<JsonNode> newAdmin = rest.exchange("/api/admin/users", HttpMethod.POST,
                json(Map.of("email", "created-" + System.nanoTime() + "@test",
                        "password", "Passw0rd!123", "firstName", "New", "lastName", "Admin",
                        "role", "ROLE_ADMIN"), admin.token()), JsonNode.class);
        assertThat(newAdmin.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(newAdmin.getBody().path("role").asText()).isEqualTo("ADMIN");

        // delete the (now instructor) user
        ResponseEntity<Void> deleted = rest.exchange(
                "/api/admin/users/" + target.user().id(), HttpMethod.DELETE,
                json(null, admin.token()), Void.class);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void adminCanOverrideSubmissionGrade() throws Exception {
        AuthResponse admin = admin();
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);

        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "ADM-" + System.nanoTime(), "title", "Admin Course",
                        "semester", "Fall 2026"), instructor.token()), JsonNode.class);
        enrollStudent(course.path("id").asLong(), student, instructor);
        JsonNode assignment = rest.postForObject("/api/assignments",
                json(Map.of("courseId", course.path("id").asLong(), "title", "Admin Lab",
                        "maxXp", 500), instructor.token()), JsonNode.class);
        JsonNode sub = rest.postForObject("/api/submissions",
                json(Map.of("assignmentId", assignment.path("id").asLong(),
                        "studentComment", "https://github.com/x/y"), student.token()), JsonNode.class);

        ResponseEntity<JsonNode> overridden = rest.exchange(
                "/api/admin/submissions/" + sub.path("id").asLong() + "/grade", HttpMethod.PUT,
                json(Map.of("grade", 95, "xpAwarded", 400, "status", "GRADED",
                        "instructorFeedback", "Fixed by admin"), admin.token()), JsonNode.class);
        assertThat(overridden.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(overridden.getBody().path("grade").asInt()).isEqualTo(95);
        assertThat(overridden.getBody().path("status").asText()).isEqualTo("GRADED");
    }
}