package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.LeaderboardEntryResponse;
import com.skillforge.lms.entity.StudentProfile;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.UserRole;
import com.skillforge.lms.entity.StudentGroup;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.StudentBadgeRepository;
import com.skillforge.lms.repository.StudentGroupRepository;
import com.skillforge.lms.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
    private final AuthService authService;

    @Transactional(readOnly = true)
    public Page<LeaderboardEntryResponse> leaderboard(Long groupId, String sortBy, Pageable pageable) {
        User currentUser = authService.getCurrentUser();
        List<StudentProfile> profiles;
        if (groupId == null) {
            if (currentUser.getRole() == UserRole.ROLE_STUDENT) {
                // Студент видит только свою группу (а не глобальный список всех студентов)
                StudentGroup own = profileRepository.findByUser(currentUser)
                        .map(StudentProfile::getStudentGroup).orElse(null);
                profiles = own == null ? List.of() : profileRepository.findByStudentGroup(own);
            } else {
                profiles = profileRepository.findAll();
            }
        } else {
            StudentGroup group = groupRepository.findById(groupId)
                    .orElseThrow(() -> new ResourceNotFoundException("Группа не найдена"));
            if (currentUser.getRole() == UserRole.ROLE_INSTRUCTOR) {
                if (group.getInstructor() == null || !group.getInstructor().getId().equals(currentUser.getId())) {
                    throw new ResourceNotFoundException("Группа не найдена");
                }
            } else if (currentUser.getRole() == UserRole.ROLE_STUDENT) {
                boolean member = profileRepository.findByUser(currentUser)
                        .map(p -> p.getStudentGroup() != null && p.getStudentGroup().getId().equals(groupId))
                        .orElse(false);
                if (!member) {
                    throw new ResourceNotFoundException("Группа не найдена");
                }
            }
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

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), profiles.size());
        List<StudentProfile> pagedProfiles = profiles.subList(start, end);

        List<LeaderboardEntryResponse> content = IntStream.range(start, end).mapToObj(i -> {
            StudentProfile profile = pagedProfiles.get(i - start);
            User user = profile.getUser();
            List<String> badges = studentBadgeRepository.findByStudent(user).stream()
                    .limit(3).map(sb -> sb.getBadge().getName()).toList();
            return new LeaderboardEntryResponse(i + 1, user.getId(),
                    user.getFirstName() + " " + user.getLastName(),
                    profile.getLevel(), profile.getCurrentXp(), profile.getStreakDays(), badges);
        }).toList();

        return new PageImpl<>(content, pageable, profiles.size());
    }
}
