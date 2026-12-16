package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.JudgeResultResponse;
import com.skillforge.lms.entity.TestCase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JudgeServiceTest {

    private final JudgeService judge = new JudgeService(30, 5);

    private TestCase tc(String input, String expected, boolean hidden) {
        return TestCase.builder().inputData(input).expectedOutput(expected)
                .orderIndex(0).isHidden(hidden).build();
    }

    @Test
    void passesWhenOutputMatches() {
        String code = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Hello");
                    }
                }""";
        JudgeResultResponse result = judge.judge(code, List.of(tc(null, "Hello", false)));
        assertThat(result.passed()).isEqualTo(1);
        assertThat(result.total()).isEqualTo(1);
        assertThat(result.compileError()).isNull();
        assertThat(result.results().get(0).passed()).isTrue();
    }

    @Test
    void usesStdinAndFailsOnMismatch() {
        String code = """
                import java.util.Scanner;
                public class Main {
                    public static void main(String[] args) {
                        System.out.println(new Scanner(System.in).nextInt() * 2);
                    }
                }""";
        JudgeResultResponse ok = judge.judge(code, List.of(tc("21", "42", false)));
        assertThat(ok.passed()).isEqualTo(1);

        JudgeResultResponse fail = judge.judge(code, List.of(tc("21", "43", false)));
        assertThat(fail.passed()).isZero();
        assertThat(fail.results().get(0).actual()).isEqualTo("42");
    }

    @Test
    void compileErrorReported() {
        JudgeResultResponse result = judge.judge("class Main { oops }",
                List.of(tc(null, "x", false)));
        assertThat(result.passed()).isZero();
        assertThat(result.compileError()).isNotBlank();
    }

    @Test
    void hiddenTestDoesNotLeakExpectedOutput() {
        String code = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("wrong");
                    }
                }""";
        JudgeResultResponse result = judge.judge(code, List.of(tc(null, "secret", true)));
        assertThat(result.passed()).isZero();
        assertThat(result.results().get(0).expected()).isNull();
        assertThat(result.results().get(0).actual()).isNull();
        assertThat(result.results().get(0).hidden()).isTrue();
    }

    @Test
    void infiniteLoopIsTerminatedByTimeout() {
        JudgeService fast = new JudgeService(30, 1);
        String code = """
                public class Main {
                    public static void main(String[] args) {
                        while (true) { }
                    }
                }""";
        JudgeResultResponse result = fast.judge(code, List.of(tc(null, "x", true)));
        assertThat(result.passed()).isZero();
        assertThat(result.results().get(0).passed()).isFalse();
        // hidden-тест при таймауте тоже не раскрывает данных
        assertThat(result.results().get(0).expected()).isNull();
        assertThat(result.results().get(0).actual()).isNull();
    }

    @Test
    void hugeOutputIsTruncatedInsteadOfBuffered() {
        JudgeService fast = new JudgeService(30, 5);
        String code = """
                public class Main {
                    public static void main(String[] args) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < 500; i++) sb.append("0123456789012345678901234567890123456789");
                        for (int i = 0; i < 100_000; i++) System.out.println(sb);
                    }
                }""";
        JudgeResultResponse result = fast.judge(code, List.of(tc(null, "x", false)));
        assertThat(result.passed()).isZero();
        assertThat(result.results().get(0).actual()).contains("вывод обрезан");
    }

    @Test
    void localModeRequiresExplicitOptIn() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> new JudgeService("local", "podman", false, 30, 5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("local");
        // container-режим создаётся без флага allow-local
        new JudgeService("container", "podman", false, 30, 5);
    }
}
