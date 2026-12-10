package com.skillforge.lms.dto.response;
import java.util.List;
public record LeaderboardEntryResponse(Integer rank, Long studentId, String fullName, Integer level,
                                       Integer currentXp, Integer streakDays, List<String> topBadges) {}
