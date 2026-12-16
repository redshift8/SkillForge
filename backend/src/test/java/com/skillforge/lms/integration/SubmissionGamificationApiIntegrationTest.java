package com.skillforge.lms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillforge.lms.dto.response.AuthResponse;
import com.skillforge.lms.entity.Quest;
import com.skillforge.lms.entity.UserRole;
import com.skillforge.lms.repository.QuestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class SubmissionGamificationApiIntegrationTest extends ApiIntegrationTestBase {
    @Autowired
    private QuestRepository questRepository;

    @Test
    void revisionResubmissionAwardsOnlyXpDifferenceAndCompletesQuestOnce() {
        AuthResponse instructor = register(UserRole.ROLE_INSTRUCTOR);
        AuthResponse student = register(UserRole.ROLE_STUDENT);
        questRepository.save(Objects.requireNonNull(Quest.builder().title("Submit your first lab")
                .type("SUBMISSION").targetCount(1).rewardXp(50).build()));

        JsonNode course = rest.postForObject("/api/courses",
                json(Map.of("code", "XP-" + System.nanoTime(), "title", "Gamification",
                        "semester", "Fall 2026"), instructor.token()), JsonNode.class);
        enrollStudent(course.path("id").asLong(), student, instructor);
        JsonNode assignment = rest.postForObject("/api/assignments",
                json(Map.of("courseId", course.path("id").asLong(), "title", "XP Lab",
                        "maxXp", 500), instructor.token()), JsonNode.class);
        long assignmentId = assignment.path("id").asLong();

        JsonNode firstSubmission = rest.postForObject("/api/submissions",
                json(Map.of("assignmentId", assignmentId,
                        "studentComment", "https://github.com/student/lab"), student.token()), JsonNode.class);
        assertThat(firstSubmission.path("attemptNumber").asInt()).isEqualTo(1);

        ResponseEntity<JsonNode> pending = rest.exchange(
                "/api/submissions/pending", HttpMethod.GET,
                json(null, instructor.token()), JsonNode.class);
        assertThat(pending.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(pending).findValuesAsText("studentComment"))
                .contains("https://github.com/student/lab");
        ResponseEntity<JsonNode> assignmentDetail = rest.exchange(
                "/api/assignments/" + assignmentId, HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(assignmentDetail.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(assignmentDetail).path("submissions").size()).isEqualTo(1);

        ResponseEntity<JsonNode> revision = rest.exchange(
                "/api/submissions/" + firstSubmission.path("id").asLong() + "/grade",
                HttpMethod.PUT, json(Map.of("grade", 60, "xpAwarded", 100,
                        "status", "NEEDS_REVISION", "instructorFeedback", "Add tests"), instructor.token()),
                JsonNode.class);
        assertThat(revision.getStatusCode()).isEqualTo(HttpStatus.OK);

        JsonNode secondSubmission = rest.postForObject("/api/submissions",
                json(Map.of("assignmentId", assignmentId,
                        "studentComment", "https://github.com/student/lab-v2"), student.token()), JsonNode.class);
        assertThat(secondSubmission.path("attemptNumber").asInt()).isEqualTo(2);
        assertThat(secondSubmission.path("isLatest").asBoolean()).isTrue();

        ResponseEntity<JsonNode> graded = rest.exchange(
                "/api/submissions/" + secondSubmission.path("id").asLong() + "/grade",
                HttpMethod.PUT, json(Map.of("grade", 90, "xpAwarded", 200,
                        "status", "GRADED", "instructorFeedback", "Good"), instructor.token()),
                JsonNode.class);
        assertThat(graded.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> profile = rest.exchange("/api/profile/me", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(profile.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode profileBody = responseBody(profile);
        assertThat(profileBody.path("profile").path("currentXp").asInt()).isEqualTo(250);
        assertThat(profileBody.path("profile").path("level").asInt()).isEqualTo(1);

        ResponseEntity<JsonNode> gradedAssignments = rest.exchange(
                "/api/assignments?status=GRADED", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(gradedAssignments.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(gradedAssignments).findValuesAsText("title")).contains("XP Lab");
        ResponseEntity<JsonNode> pendingAssignments = rest.exchange(
                "/api/assignments?status=PENDING", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(pendingAssignments.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(pendingAssignments).findValuesAsText("title")).doesNotContain("XP Lab");

        ResponseEntity<JsonNode> quests = rest.exchange("/api/quests", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        JsonNode questsBody = responseBody(quests);
        // GET /api/quests returns a Spring Page, not a bare array.
        assertThat(questsBody.path("content").size()).isEqualTo(1);
        assertThat(questsBody.path("content").get(0).path("isCompleted").asBoolean()).isTrue();
        assertThat(questsBody.path("content").get(0).path("currentProgress").asInt()).isEqualTo(1);

        ResponseEntity<JsonNode> notifications = rest.exchange("/api/notifications", HttpMethod.GET,
                json(null, student.token()), JsonNode.class);
        assertThat(notifications.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(notifications).size()).isGreaterThanOrEqualTo(3);
        ResponseEntity<JsonNode> readAll = rest.exchange("/api/notifications/read-all", HttpMethod.PATCH,
                json(Map.of(), student.token()), JsonNode.class);
        assertThat(readAll.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseBody(readAll).path("status").asText()).isEqualTo("OK");
    }
}
