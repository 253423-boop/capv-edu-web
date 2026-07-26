package com.capvedu.repository;

import com.capvedu.dto.SubjectLevelAssignment;
import com.capvedu.dto.TeacherDetailResponse;
import com.capvedu.dto.TeacherListResponse;
import com.capvedu.dto.TeachingAssignment;

import java.util.List;
import java.util.Optional;

public interface TeacherRepository {
    TeacherDetailResponse createTeacher(long userId, String nombre, List<SubjectLevelAssignment> assignments);

    Optional<TeacherDetailResponse> findTeacherById(long id);

    List<TeacherListResponse> listTeachers(String nombre, int page, int pageSize);

    int countTeachers(String nombre);

    TeacherDetailResponse updateTeacher(long id, String nombre, List<SubjectLevelAssignment> assignments);

    boolean teacherExists(long id);

    boolean docenteHasSubjectAtLevel(long docenteId, long nivelId, long materiaId);
}
