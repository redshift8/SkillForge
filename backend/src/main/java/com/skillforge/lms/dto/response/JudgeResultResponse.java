package com.skillforge.lms.dto.response;

import java.util.List;

/** Результат автопроверки сдачи по тест-кейсам. */
public record JudgeResultResponse(
        Integer passed,
        Integer total,
        String compileError,
        List<TestResult> results) {

    public record TestResult(
            Integer index,
            Boolean passed,
            String expected,
            String actual,
            Boolean hidden) {}

    public static JudgeResultResponse compileError(int total, String error) {
        return new JudgeResultResponse(0, total, error, List.of());
    }
}
