package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.StudentGroupRequest;
import com.skillforge.lms.dto.response.StudentGroupResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.StudentGroupRepository;
import com.skillforge.lms.repository.StudentProfileRepository;
import com.skillforge.lms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudentGroupService {
    private final StudentGroupRepository groupRepository;
    private final StudentProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public List<StudentGroupResponse> list() {
        User user = authService.getCurrentUser();
        if (user.getRole() == UserRole.ROLE_INSTRUCTOR) {
            return groupRepository.findByInstructor(user).stream().map(StudentGroupResponse::from).toList();
        }
        return profileRepository.findByUser(user)
                .map((@NonNull StudentProfile profile) -> profile.getStudentGroup())
                .map(StudentGroupResponse::from).stream().toList();
    }

    @Transactional(readOnly = true)
    public StudentGroupResponse get(@NonNull Long groupId) {
        User user = authService.getCurrentUser();
        StudentGroup group;
        if (user.getRole() == UserRole.ROLE_INSTRUCTOR) {
            group = groupRepository.findByIdAndInstructor(groupId, user)
                    .orElseThrow(() -> new ResourceNotFoundException("Группа не найдена"));
        } else {
            group = profileRepository.findByUser(user)
                    .map((@NonNull StudentProfile profile) -> profile.getStudentGroup())
                    .filter(assignedGroup -> assignedGroup.getId().equals(groupId))
                    .orElseThrow(() -> new ResourceNotFoundException("Группа не найдена"));
        }
        return StudentGroupResponse.from(group);
    }

    @Transactional
    public StudentGroupResponse create(StudentGroupRequest request) {
        User instructor = requireInstructor();
        StudentGroup group = groupRepository.save(Objects.requireNonNull(StudentGroup.builder()
                .name(request.name().trim()).instructor(instructor).build()));
        return StudentGroupResponse.from(group);
    }

    @Transactional
    public StudentGroupResponse update(@NonNull Long groupId, StudentGroupRequest request) {
        StudentGroup group = getOwnedGroup(groupId);
        group.setName(request.name().trim());
        return StudentGroupResponse.from(groupRepository.save(group));
    }

    @Transactional
    public void delete(@NonNull Long groupId) {
        StudentGroup group = getOwnedGroup(groupId);
        profileRepository.findByStudentGroup(group).forEach(profile -> profile.setStudentGroup(null));
        groupRepository.delete(Objects.requireNonNull(group));
    }

    @Transactional
    public void addStudent(@NonNull Long groupId, @NonNull Long studentId) {
        StudentGroup group = getOwnedGroup(groupId);
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        if (student.getRole() != UserRole.ROLE_STUDENT) {
            throw new BadRequestException("В группу можно добавить только студента");
        }
        StudentProfile profile = profileRepository.findByUser(student)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль студента не найден"));
        StudentGroup currentGroup = profile.getStudentGroup();
        if (currentGroup != null && !currentGroup.getInstructor().getId().equals(group.getInstructor().getId())) {
            throw new AccessDeniedException("Студент уже состоит в группе другого преподавателя");
        }
        profile.setStudentGroup(group);
    }

    @Transactional
    public void removeStudent(@NonNull Long groupId, @NonNull Long studentId) {
        StudentGroup group = getOwnedGroup(groupId);
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        StudentProfile profile = profileRepository.findByUser(student)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль студента не найден"));
        if (profile.getStudentGroup() == null || !profile.getStudentGroup().getId().equals(group.getId())) {
            throw new ResourceNotFoundException("Студент не состоит в этой группе");
        }
        profile.setStudentGroup(null);
    }

    private User requireInstructor() {
        User user = authService.getCurrentUser();
        if (user.getRole() != UserRole.ROLE_INSTRUCTOR) {
            throw new AccessDeniedException("Требуется роль преподавателя");
        }
        return user;
    }

    private StudentGroup getOwnedGroup(@NonNull Long groupId) {
        User instructor = requireInstructor();
        return groupRepository.findByIdAndInstructor(groupId, instructor)
                .orElseThrow(() -> new ResourceNotFoundException("Группа не найдена"));
    }
}
