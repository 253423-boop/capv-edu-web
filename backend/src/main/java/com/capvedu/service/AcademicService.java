package com.capvedu.service;

import com.capvedu.dto.DashboardResponse;
import com.capvedu.dto.LevelResponse;
import com.capvedu.dto.SubjectResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.repository.AcademicRepository;
import com.capvedu.repository.DuplicateNameException;
import io.javalin.http.HttpStatus;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class AcademicService {
    private final AcademicRepository repository;

    public AcademicService(AcademicRepository repository) {
        this.repository = repository;
    }

    public List<LevelResponse> listLevels() {
        return repository.listLevels();
    }

    public LevelResponse createLevel(String name, String description) {
        try {
            return repository.createLevel(name, description);
        } catch (DuplicateNameException exception) {
            throw duplicateName("nombre");
        }
    }

    public void deleteLevel(long id) {
        if (repository.findLevel(id).isEmpty()) {
            throw notFound("Nivel no encontrado.");
        }
        repository.deleteLevel(id);
    }

    public List<SubjectResponse> listSubjects() {
        return repository.listSubjects();
    }

    public SubjectResponse createSubject(String name, String description, List<Long> levelIds) {
        List<Long> selectedLevels = unique(levelIds);
        var existing = repository.listSubjects().stream()
                .filter(subject -> subject.nombre().equalsIgnoreCase(name.trim()))
                .findFirst();
        if (existing.isPresent()) {
            var combinedLevels = new LinkedHashSet<Long>();
            existing.get().niveles().forEach(level -> combinedLevels.add(level.id()));
            combinedLevels.addAll(selectedLevels);
            return replaceSubjectLevels(existing.get().id(), combinedLevels.stream().toList());
        }
        try {
            return repository.createSubject(name, description, selectedLevels);
        } catch (DuplicateNameException exception) {
            throw duplicateName("nombre");
        } catch (IllegalArgumentException exception) {
            throw invalidLevels();
        }
    }

    public SubjectResponse replaceSubjectLevels(long subjectId, List<Long> levelIds) {
        try {
            SubjectResponse response = repository.replaceSubjectLevels(subjectId, unique(levelIds));
            if (response == null) {
                throw notFound("Materia no encontrada.");
            }
            return response;
        } catch (IllegalArgumentException exception) {
            throw invalidLevels();
        }
    }

    public void deleteSubject(long id) {
        if (!repository.deleteSubject(id)) {
            throw notFound("Materia no encontrada.");
        }
    }

    public DashboardResponse dashboard() {
        return repository.dashboard();
    }

    private List<Long> unique(List<Long> levelIds) {
        if (levelIds == null) {
            return List.of();
        }
        return new LinkedHashSet<>(levelIds).stream().toList();
    }

    private ApiException duplicateName(String field) {
        return new ApiException(
                HttpStatus.CONFLICT,
                "NOMBRE_DUPLICADO",
                "Ya existe un registro activo con ese nombre.",
                Map.of(field, "duplicado")
        );
    }

    private ApiException invalidLevels() {
        return new ApiException(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "VALIDACION_FALLIDA",
                "Revisa los niveles enviados.",
                Map.of("nivelIds", "Contiene niveles inexistentes")
        );
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", message);
    }
}
