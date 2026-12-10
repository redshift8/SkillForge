package com.skillforge.lms.dto.response;
import java.util.List;
import java.util.Map;
public record ProfileResponse(UserResponse user, StudentProfileResponse profile,
                              List<BadgeResponse> badges,
                              List<XpTransactionResponse> xpTransactions,
                              List<Map<String, Object>> activityByDay) {
    public record BadgeResponse(Long id, String name, String description, String icon, Boolean isUnlocked) {}
}
