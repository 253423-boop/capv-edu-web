package com.capvedu.repository;

import com.capvedu.dto.DashboardResponse;
import com.capvedu.dto.LevelResponse;
import com.capvedu.dto.SubjectResponse;

import java.util.List;
import java.util.Optional;

public interface AcademicRepository {
    List<LevelResponse> listLevels();

    Optional<LevelResponse> findLevel(long id);

    LevelResponse createLevel(String name, String description);

    boolean deleteLevel(long id);

    List<SubjectResponse> listSubjects();

    Optional<SubjectResponse> findSubject(long id);

    SubjectResponse createSubject(String name, String description, List<Long> levelIds);

    SubjectResponse replaceSubjectLevels(long subjectId, List<Long> levelIds);

    boolean deleteSubject(long id);

    DashboardResponse dashboard();
}
