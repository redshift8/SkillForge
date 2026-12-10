package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.StudentProfile;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.UserRole;
public record UserResponse(Long id, String email, String fullName, UserRole role, StudentProfileResponse profile) {
    public static UserResponse from(User user) {
        StudentProfile profile = user.getStudentProfile();
        StudentProfileResponse profileResponse = profile == null ? null : new StudentProfileResponse(
                profile.getLevel(), profile.getCurrentXp(), profile.getStreakDays(), profile.getLastActivityDate());
        return new UserResponse(user.getId(), user.getEmail(),
                user.getFirstName() + " " + user.getLastName(), user.getRole(), profileResponse);
    }
}
