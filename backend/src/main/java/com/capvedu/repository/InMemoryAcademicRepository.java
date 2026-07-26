package com.capvedu.repository;

import com.capvedu.dto.DashboardResponse;
import com.capvedu.dto.LevelResponse;
import com.capvedu.dto.SubjectResponse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryAcademicRepository implements AcademicRepository {
    private final AtomicLong levelSequence = new AtomicLong(0);
    private final AtomicLong subjectSequence = new AtomicLong(0);
    private final Map<Long, LevelRecord> levels = new ConcurrentHashMap<>();
    private final Map<Long, SubjectRecord> subjects = new ConcurrentHashMap<>();

    public InMemoryAcademicRepository(boolean seedDemoData) {
        if (seedDemoData) {
            LevelResponse primaria = createLevel("Primaria", "Educacion primaria");
            LevelResponse secundaria = createLevel("Secundaria", "Educacion secundaria");
            LevelResponse preparatoria = createLevel("Preparatoria", "Educacion media superior");
            LevelResponse universidad = createLevel("Universidad", "Educacion superior");
            createSubject("Matematicas", "Aritmetica, algebra, geometria y calculo", List.of(
                    primaria.id(), secundaria.id(), preparatoria.id(), universidad.id()));
            createSubject("Fisica", "Mecanica, energia, ondas y electricidad", List.of(
                    secundaria.id(), preparatoria.id(), universidad.id()));
            createSubject("Quimica", "Quimica general, organica e inorganica", List.of(
                    secundaria.id(), preparatoria.id(), universidad.id()));
            createSubject("Ingles", "Comprension, gramatica y conversacion", List.of(
                    primaria.id(), secundaria.id(), preparatoria.id(), universidad.id()));
        }
    }

    @Override
    public List<LevelResponse> listLevels() {
        return levels.values().stream()
                .filter(LevelRecord::active)
                .sorted(Comparator.comparing(LevelRecord::name))
                .map(this::levelResponse)
                .toList();
    }

    @Override
    public Optional<LevelResponse> findLevel(long id) {
        LevelRecord level = levels.get(id);
        return level == null || !level.active() ? Optional.empty() : Optional.of(levelResponse(level));
    }

    @Override
    public synchronized LevelResponse createLevel(String name, String description) {
        ensureUniqueLevelName(name);
        long id = levelSequence.incrementAndGet();
        LevelRecord level = new LevelRecord(id, name.trim(), clean(description), true);
        levels.put(id, level);
        return levelResponse(level);
    }

    @Override
    public boolean deleteLevel(long id) {
        LevelRecord current = levels.get(id);
        if (current == null || !current.active()) {
            return false;
        }
        levels.put(id, new LevelRecord(current.id(), current.name(), current.description(), false));
        return true;
    }

    @Override
    public List<SubjectResponse> listSubjects() {
        return subjects.values().stream()
                .filter(SubjectRecord::active)
                .sorted(Comparator.comparing(SubjectRecord::name))
                .map(this::subjectResponse)
                .toList();
    }

    @Override
    public Optional<SubjectResponse> findSubject(long id) {
        SubjectRecord subject = subjects.get(id);
        return subject == null || !subject.active() ? Optional.empty() : Optional.of(subjectResponse(subject));
    }

    @Override
    public synchronized SubjectResponse createSubject(String name, String description, List<Long> levelIds) {
        ensureUniqueSubjectName(name);
        Set<Long> levels = validLevelIds(levelIds);
        long id = subjectSequence.incrementAndGet();
        SubjectRecord subject = new SubjectRecord(id, name.trim(), clean(description), true, levels);
        subjects.put(id, subject);
        return subjectResponse(subject);
    }

    @Override
    public synchronized SubjectResponse replaceSubjectLevels(long subjectId, List<Long> levelIds) {
        SubjectRecord current = subjects.get(subjectId);
        if (current == null || !current.active()) {
            return null;
        }
        SubjectRecord updated = new SubjectRecord(
                current.id(),
                current.name(),
                current.description(),
                true,
                validLevelIds(levelIds)
        );
        subjects.put(subjectId, updated);
        return subjectResponse(updated);
    }

    @Override
    public boolean deleteSubject(long id) {
        SubjectRecord current = subjects.get(id);
        if (current == null || !current.active()) {
            return false;
        }
        subjects.put(id, new SubjectRecord(current.id(), current.name(), current.description(), false, current.levelIds()));
        return true;
    }

    @Override
    public DashboardResponse dashboard() {
        return new DashboardResponse(1, 2, 3, 0, 0, listLevels().size(), listSubjects().size());
    }

    private void ensureUniqueLevelName(String name) {
        String normalized = normalize(name);
        boolean exists = levels.values().stream()
                .filter(LevelRecord::active)
                .anyMatch(level -> normalize(level.name()).equals(normalized));
        if (exists) {
            throw new DuplicateNameException(name);
        }
    }

    private void ensureUniqueSubjectName(String name) {
        String normalized = normalize(name);
        boolean exists = subjects.values().stream()
                .filter(SubjectRecord::active)
                .anyMatch(subject -> normalize(subject.name()).equals(normalized));
        if (exists) {
            throw new DuplicateNameException(name);
        }
    }

    private Set<Long> validLevelIds(List<Long> levelIds) {
        Set<Long> unique = new LinkedHashSet<>(levelIds == null ? List.of() : levelIds);
        List<Long> missing = unique.stream().filter(id -> findLevel(id).isEmpty()).toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Niveles inexistentes: " + missing);
        }
        return unique;
    }

    private SubjectResponse subjectResponse(SubjectRecord subject) {
        List<LevelResponse> subjectLevels = new ArrayList<>();
        for (Long levelId : subject.levelIds()) {
            findLevel(levelId).ifPresent(subjectLevels::add);
        }
        return new SubjectResponse(subject.id(), subject.name(), subject.description(), subject.active(), subjectLevels);
    }

    private LevelResponse levelResponse(LevelRecord level) {
        return new LevelResponse(level.id(), level.name(), level.description(), level.active());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record LevelRecord(long id, String name, String description, boolean active) {}

    private record SubjectRecord(long id, String name, String description, boolean active, Set<Long> levelIds) {}
}
