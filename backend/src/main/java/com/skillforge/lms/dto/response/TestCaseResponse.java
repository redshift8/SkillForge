package com.skillforge.lms.dto.response;

import com.skillforge.lms.entity.TestCase;
import java.util.List;

public record TestCaseResponse(
        Long id, String inputData, String expectedOutput, Integer orderIndex, Boolean isHidden) {
    public static TestCaseResponse from(TestCase tc) {
        return new TestCaseResponse(tc.getId(), tc.getInputData(), tc.getExpectedOutput(),
                tc.getOrderIndex(), tc.getIsHidden());
    }
    public static List<TestCaseResponse> from(List<TestCase> list) {
        return list.stream().map(TestCaseResponse::from).toList();
    }
}
