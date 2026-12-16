package com.skillforge.lms.config;

import com.skillforge.lms.entity.CourseEnrollment;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.repository.CourseEnrollmentRepository;
import com.skillforge.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Idempotent demo dataset for local development. Disabled in tests (app.demo-seed=false)
 * and in any profile that sets app.demo-seed=false. Safe to run repeatedly.
 */
@Configuration
@RequiredArgsConstructor
public class DemoDataConfig {

    @Bean
    @ConditionalOnProperty(name = "app.demo-seed", havingValue = "true")
    ApplicationRunner demoData(UserRepository userRepository,
                              StudentProfileRepository studentProfileRepository,
                              CourseRepository courseRepository,
                              AssignmentRepository assignmentRepository,
                              SubmissionRepository submissionRepository,
                              QuestRepository questRepository,
                              QuestProgressRepository questProgressRepository,
                              TestCaseRepository testCaseRepository,
                              CourseEnrollmentRepository enrollmentRepository,
                              PasswordEncoder passwordEncoder) {
        return args -> seed(userRepository, studentProfileRepository, courseRepository,
                assignmentRepository, submissionRepository, questRepository,
                questProgressRepository, testCaseRepository, enrollmentRepository, passwordEncoder);
    }

    @Transactional
    void seed(UserRepository userRepository,
              StudentProfileRepository studentProfileRepository,
              CourseRepository courseRepository,
              AssignmentRepository assignmentRepository,
              SubmissionRepository submissionRepository,
              QuestRepository questRepository,
              QuestProgressRepository questProgressRepository,
              TestCaseRepository testCaseRepository,
              CourseEnrollmentRepository enrollmentRepository,
              PasswordEncoder passwordEncoder) {

        if (userRepository.findByEmail("teacher@skillforge.test").isPresent()) {
            return; // already seeded
        }

        User teacher = userRepository.save(User.builder()
                .email("teacher@skillforge.test")
                .passwordHash(passwordEncoder.encode("Passw0rd!123"))
                .firstName("Иван").lastName("Инструктор")
                .role(UserRole.ROLE_INSTRUCTOR).build());

        userRepository.save(User.builder()
                .email("admin@skillforge.test")
                .passwordHash(passwordEncoder.encode("Passw0rd!123"))
                .firstName("Админ").lastName("Системный")
                .role(UserRole.ROLE_ADMIN).build());

        User student = userRepository.save(User.builder()
                .email("student@skillforge.test")
                .passwordHash(passwordEncoder.encode("Passw0rd!123"))
                .firstName("Анна").lastName("Студент")
                .role(UserRole.ROLE_STUDENT).build());

        StudentProfile profile = studentProfileRepository.save(StudentProfile.builder()
                .user(student).level(1).currentXp(0).streakDays(1).build());
        student.setStudentProfile(profile);

        Course course = courseRepository.save(Course.builder()
                .code("IT-101").title("Java Spring")
                .description("Основы Spring Boot: DI, JPA, REST")
                .semester("Fall 2026").instructor(teacher).build());
        enrollmentRepository.save(CourseEnrollment.builder().course(course).student(student).build());

        Assignment lab1 = assignmentRepository.save(Assignment.builder()
                .course(course).title("Лабораторная 1: REST API").maxXp(500)
                .description("CRUD API на Spring Boot: контроллеры, сервисы, валидация.")
                .checklist("1. Контроллеры\n2. Сервисный слой\n3. Валидация")
                .build());

        Assignment lab2 = assignmentRepository.save(Assignment.builder()
                .course(course).title("Лабораторная 2: БД").maxXp(300)
                .description("Модели данных, связи, запросы JPQL.")
                .checklist("1. Сущности\n2. Связи\n3. JPQL-запросы")
                .build());

        Assignment lab3 = assignmentRepository.save(Assignment.builder()
                .course(course).title("Лабораторная 3: Паттерны").maxXp(400)
                .description("Паттерны проектирования в Spring: DI, DAO, MVC.")
                .checklist("1. DI\n2. DAO\n3. MVC")
                .build());

        OffsetDateTime now = OffsetDateTime.now(ZoneId.of("Asia/Almaty"));

        // Lab 1 -> GRADED with XP
        Submission sub1 = submissionRepository.save(Submission.builder()
                .assignment(lab1).student(student).studentComment("https://github.com/student/lab1")
                .status(SubmissionStatus.GRADED).grade(85).xpAwarded(250)
                .attemptNumber(1).isLatest(true).instructorFeedback("Хорошая работа, добавьте тесты.")
                .submittedAt(now.minusDays(2)).build());

        // Lab 2 -> NEEDS_REVISION with feedback
        Submission sub2 = submissionRepository.save(Submission.builder()
                .assignment(lab2).student(student).studentComment("https://github.com/student/lab2")
                .status(SubmissionStatus.NEEDS_REVISION).grade(60).xpAwarded(150)
                .attemptNumber(1).isLatest(true).instructorFeedback("Нужно нормализовать схему.")
                .submittedAt(now.minusDays(1)).build());

        // Lab 3 -> PENDING (left in the instructor queue)
        submissionRepository.save(Submission.builder()
                .assignment(lab3).student(student).studentComment("https://github.com/student/lab3")
                .status(SubmissionStatus.PENDING).attemptNumber(1).isLatest(true)
                .submittedAt(now).build());

        // XP for the graded work + a transaction row so XP history looks real
        profile.setCurrentXp(400);
        studentProfileRepository.save(profile);

        // Quests
        Quest q1 = questRepository.save(Quest.builder().title("Сдай первую лабораторную")
                .type("SUBMISSION").targetCount(1).rewardXp(100).build());
        Quest q2 = questRepository.save(Quest.builder().title("Сдай три лабораторные")
                .type("SUBMISSION").targetCount(3).rewardXp(300).build());
        Quest q3 = questRepository.save(Quest.builder().title("Сдай пять лабораторных")
                .type("SUBMISSION").targetCount(5).rewardXp(500).build());

        questProgressRepository.save(QuestProgress.builder().student(student).quest(q1)
                .currentProgress(1).completed(true).build());
        questProgressRepository.save(QuestProgress.builder().student(student).quest(q2)
                .currentProgress(2).completed(false).build());
        questProgressRepository.save(QuestProgress.builder().student(student).quest(q3)
                .currentProgress(0).completed(false).build());

        // Lab 4 -> автопроверяемое задание (редактор кода + JudgeService)
        Assignment lab4 = assignmentRepository.save(Assignment.builder()
                .course(course).title("Лабораторная 4: FizzBuzz (автопроверка)").maxXp(300)
                .description("Напишите класс Main с методом main(String[] args). "
                        + "Программа читает число N из stdin и выводит числа 1..N, где кратные 3 — Fizz, "
                        + "кратные 5 — Buzz, кратные 15 — FizzBuzz.")
                .starterCode("""
                        import java.util.Scanner;

                        public class Main {
                            public static void main(String[] args) {
                                Scanner in = new Scanner(System.in);
                                int n = in.nextInt();
                                // TODO: выведите FizzBuzz для 1..n
                            }
                        }""")
                .build());
        testCaseRepository.save(TestCase.builder().assignment(lab4).inputData("5")
                .expectedOutput("1\n2\nFizz\n4\nBuzz").orderIndex(0).isHidden(false).build());
        testCaseRepository.save(TestCase.builder().assignment(lab4).inputData("3")
                .expectedOutput("1\n2\nFizz").orderIndex(1).isHidden(false).build());
        testCaseRepository.save(TestCase.builder().assignment(lab4).inputData("15")
                .expectedOutput("""
                        1
                        2
                        Fizz
                        4
                        Buzz
                        Fizz
                        7
                        8
                        Fizz
                        Buzz
                        11
                        Fizz
                        13
                        14
                        FizzBuzz""")
                .orderIndex(2).isHidden(true).build());

        // Activity log entries for the dashboard feed
        // (submissions already persisted above; XP/activity reflected via profile currentXp)
    }
}