package com.skillforge.lms.dto.response;
import java.time.LocalDate;
public record StudentProfileResponse(Integer level, Integer currentXp, Integer streakDays, LocalDate lastActivityDate) {}
