package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.LeaderboardEntryResponse;
import com.skillforge.lms.entity.StudentProfile;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.StudentGroup;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.StudentBadgeRepository;
import com.skillforge.lms.repository.StudentGroupRepository;
import com.skillforge.lms.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class LeaderboardService {
    private final StudentProfileRepository profileRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final StudentGroupRepository groupRepository;

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> leaderboard(Long groupId, String sortBy) {
        List<StudentProfile> profiles;
        if (groupId == null) {
            profiles = profileRepository.findAll();
        } else {
            StudentGroup group = groupRepository.findById(groupId)
                    .orElseThrow(() -> new ResourceNotFoundException("Группа не найдена"));
            profiles = profileRepository.findByStudentGroup(group);
        }
        Comparator<StudentProfile> comparator = switch (sortBy.toLowerCase()) {
            case "xp", "currentxp" -> Comparator.comparing(
                    (@NonNull StudentProfile profile) -> profile.getCurrentXp());
            case "level" -> Comparator.comparing((@NonNull StudentProfile profile) -> profile.getLevel());
            case "streak", "streakdays" -> Comparator.comparing(
                    (@NonNull StudentProfile profile) -> profile.getStreakDays());
            default -> throw new BadRequestException("sortBy должен быть xp, level или streakDays");
        };
        profiles.sort(comparator.reversed().thenComparing(profile -> profile.getUser().getId()));
        List<User> users = profiles.stream()
                .map((@NonNull StudentProfile profile) -> profile.getUser()).toList();
        return IntStream.range(0, profiles.size()).mapToObj(i -> {
            StudentProfile profile = profiles.get(i);
            User user = users.get(i);
            List<String> badges = studentBadgeRepository.findByStudent(user).stream()
                    .limit(3).map(sb -> sb.getBadge().getName()).toList();
            return new LeaderboardEntryResponse(i + 1, user.getId(),
                    user.getFirstName() + " " + user.getLastName(),
                    profile.getLevel(), profile.getCurrentXp(), profile.getStreakDays(), badges);
        }).toList();
    }
}
