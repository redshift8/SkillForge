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

class CourseEnrollmentIntegrationTest extends ApiIntegrationTestBase {

    @Test
    void unenrolledStudentCannotSeeOrSubmitCourseAssignments() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "ENR-" + System.nanoTime(), "title", "Enrollment",
                        "semester", "Fall 2026"), instructor.token()), JsonNode.class);
        long courseId = course.path("id").asLong();
        JsonNode assignment = rest.postForObject("/api/assignments",
                json(Map.of("courseId", courseId, "title", "Gated Lab", "maxXp", 100), instructor.token()),
                JsonNode.class);
        long assignmentId = assignment.path("id").asLong();

        // список заданий студента без записи пуст, а детали и сдача закрыты
        ResponseEntity<JsonNode> list = rest.exchange("/api/assignments?courseId=" + courseId,
                HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> detail = rest.exchange("/api/assignments/" + assignmentId,
                HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> submit = rest.exchange("/api/submissions", HttpMethod.POST,
                json(Map.of("assignmentId", assignmentId, "studentComment", "try"), student.token()),
                JsonNode.class);
        assertThat(submit.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void enrolledStudentSeesAndSubmitsCourseAssignments() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "ENR-" + System.nanoTime(), "title", "Enrollment",
                        "semester", "Fall 2026"), instructor.token()), JsonNode.class);
        long courseId = course.path("id").asLong();
        JsonNode assignment = rest.postForObject("/api/assignments",
                json(Map.of("courseId", courseId, "title", "Open Lab", "maxXp", 100), instructor.token()),
                JsonNode.class);
        long assignmentId = assignment.path("id").asLong();

        enrollStudent(courseId, student, instructor);

        ResponseEntity<JsonNode> list = rest.exchange("/api/assignments", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(list).path("content").findValuesAsText("title")).contains("Open Lab");

        ResponseEntity<JsonNode> submit = rest.exchange("/api/submissions", HttpMethod.POST,
                json(Map.of("assignmentId", assignmentId, "studentComment", "done"), student.token()),
                JsonNode.class);
        assertThat(submit.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void onlyOwnerOrAdminCanManageEnrollment() {
        AuthResponse owner = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse otherInstructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "ENR-" + System.nanoTime(), "title", "Owner check",
                        "semester", "Fall 2026"), owner.token()), JsonNode.class);
        long courseId = course.path("id").asLong();

        // чужой инструктор не может записывать на курс
        ResponseEntity<Void> foreign = rest.exchange("/api/courses/" + courseId + "/students/" + student.user().id(),
                HttpMethod.PUT, json(null, otherInstructor.token()), Void.class);
        assertThat(foreign.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // студент не может управлять записями вообще
        ResponseEntity<Void> self = rest.exchange("/api/courses/" + courseId + "/students/" + student.user().id(),
                HttpMethod.PUT, json(null, student.token()), Void.class);
        assertThat(self.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // владелец записывает; записать можно только студента, не инструктора
        enrollStudent(courseId, student, owner);
        ResponseEntity<JsonNode> roster = rest.exchange("/api/courses/" + courseId + "/students",
                HttpMethod.GET, json(null, owner.token()), JsonNode.class);
        assertThat(roster.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(roster).findValuesAsText("email")).contains(student.user().email());

        ResponseEntity<Void> notStudent = rest.exchange("/api/courses/" + courseId + "/students/" + owner.user().id(),
                HttpMethod.PUT, json(null, owner.token()), Void.class);
        assertThat(notStudent.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void instructorCanSearchStudentsButStudentCannot() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "SRCH-" + System.nanoTime(), "title", "Search",
                        "semester", "Fall 2026"), instructor.token()), JsonNode.class);
        long courseId = course.path("id").asLong();

        ResponseEntity<JsonNode> found = rest.exchange("/api/courses/" + courseId + "/students/search?q="
                        + student.user().email(), HttpMethod.GET, json(null, instructor.token()), JsonNode.class);
        assertThat(found.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(found).findValuesAsText("email")).contains(student.user().email());

        ResponseEntity<JsonNode> tooShort = rest.exchange("/api/courses/" + courseId + "/students/search?q=a",
                HttpMethod.GET, json(null, instructor.token()), JsonNode.class);
        assertThat(responseBody(tooShort).size()).isZero();

        ResponseEntity<JsonNode> studentSearch = rest.exchange("/api/courses/" + courseId + "/students/search?q="
                        + student.user().email(), HttpMethod.GET, json(null, student.token()), JsonNode.class);
        assertThat(studentSearch.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
