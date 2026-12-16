package com.skillforge.lms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Настройка автопроверки задания: стартовый код + набор тест-кейсов (полная замена). */
public record JudgeConfigRequest(
        @Size(max = 100_000) String starterCode,
        @Size(max = 200) @Valid List<TestCaseRequest> testCases) {

    public record TestCaseRequest(
            @Size(max = 100_000) String inputData,
            @Size(max = 100_000) @NotBlank String expectedOutput,
            Integer orderIndex,
            Boolean isHidden) {}
}
