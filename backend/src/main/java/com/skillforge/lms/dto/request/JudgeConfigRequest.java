package com.skillforge.lms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/** Настройка автопроверки задания: стартовый код + набор тест-кейсов (полная замена). */
public record JudgeConfigRequest(
        String starterCode,
        @Valid List<TestCaseRequest> testCases) {

    public record TestCaseRequest(
            String inputData,
            @NotBlank String expectedOutput,
            Integer orderIndex,
            Boolean isHidden) {}
}
