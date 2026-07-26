package com.capvedu.repository;

import com.capvedu.dto.SubjectLevelAssignment;
import com.capvedu.dto.TeacherDetailResponse;
import com.capvedu.dto.TeacherListResponse;
import com.capvedu.dto.TeachingAssignment;
import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryTeacherRepository implements TeacherRepository {
    private final AtomicLong teacherSequence = new AtomicLong(0);
    private final Map<Long, TeacherRecord> teachers = new ConcurrentHashMap<>();
    private final UserRepository userRepository;
    private final AcademicRepository academicRepository;

    public InMemoryTeacherRepository(UserRepository userRepository, AcademicRepository academicRepository) {
        this.userRepository = userRepository;
        this.academicRepository = academicRepository;
        seedExistingDocentes();
    }

    private void seedExistingDocentes() {
        List<AuthUser> docentes = userRepository.listByRole(Role.DOCENTE, null, null, null, 1, Integer.MAX_VALUE);
        for (AuthUser docente : docentes) {
            if (teachers.values().stream().noneMatch(r -> r.userId() == docente.id())) {
                long id = teacherSequence.incrementAndGet();
                teachers.put(id, new TeacherRecord(id, docente.id(), List.of()));
            }
        }
    }

    @Override
    public synchronized TeacherDetailResponse createTeacher(long userId, String nombre, List<SubjectLevelAssignment> assignments) {
        long id = teacherSequence.incrementAndGet();
        List<TeachingAssignment> resolved = resolveAssignments(assignments);
        teachers.put(id, new TeacherRecord(id, userId, resolved));
        return detailResponse(id, userId, nombre, resolved, null);
    }

    @Override
    public Optional<TeacherDetailResponse> findTeacherById(long id) {
        TeacherRecord record = teachers.get(id);
        if (record == null) {
            return Optional.empty();
        }
        AuthUser user = userRepository.findById(record.userId()).orElse(null);
        if (user == null) {
            return Optional.empty();
        }
        return Optional.of(detailResponse(record.id(), user.id(), user.nombreCompleto(), record.assignments(), null));
    }

    @Override
    public List<TeacherListResponse> listTeachers(String nombre, int page, int pageSize) {
        return teachers.values().stream()
                .filter(r -> nombre == null || nombre.isBlank()
                        || matchesTeacherName(r.userId(), nombre))
                .sorted(Comparator.comparing(r -> teacherName(r.userId())))
                .skip((long) (page - 1) * pageSize)
                .limit(pageSize)
                .map(this::listResponse)
                .toList();
    }

    @Override
    public int countTeachers(String nombre) {
        return (int) teachers.values().stream()
                .filter(r -> nombre == null || nombre.isBlank()
                        || matchesTeacherName(r.userId(), nombre))
                .count();
    }

    @Override
    public synchronized TeacherDetailResponse updateTeacher(long id, String nombre, List<SubjectLevelAssignment> assignments) {
        TeacherRecord record = teachers.get(id);
        if (record == null) {
            return null;
        }
        List<TeachingAssignment> resolved = resolveAssignments(assignments);
        teachers.put(id, new TeacherRecord(record.id(), record.userId(), resolved));
        return detailResponse(record.id(), record.userId(), nombre, resolved, null);
    }

    @Override
    public boolean teacherExists(long id) {
        return teachers.containsKey(id);
    }

    private boolean matchesTeacherName(long userId, String fragment) {
        String name = teacherName(userId);
        return name != null && name.toLowerCase(Locale.ROOT).contains(fragment.trim().toLowerCase(Locale.ROOT));
    }

    private String teacherName(long userId) {
        return userRepository.findById(userId)
                .map(AuthUser::nombreCompleto)
                .orElse("");
    }

    private List<TeachingAssignment> resolveAssignments(List<SubjectLevelAssignment> assignments) {
        if (assignments == null) {
            return List.of();
        }
        List<TeachingAssignment> result = new ArrayList<>();
        for (SubjectLevelAssignment a : assignments) {
            String materiaNombre = academicRepository.findSubject(a.materiaId())
                    .map(s -> s.nombre())
                    .orElse("Materia-" + a.materiaId());
            String nivelNombre = academicRepository.findLevel(a.nivelId())
                    .map(l -> l.nombre())
                    .orElse("Nivel-" + a.nivelId());
            result.add(new TeachingAssignment(a.materiaId(), materiaNombre, a.nivelId(), nivelNombre));
        }
        return result;
    }

    private TeacherDetailResponse detailResponse(
            long teacherId, long userId, String nombre,
            List<TeachingAssignment> assignments, String contrasenaTemporal
    ) {
        AuthUser user = userRepository.findById(userId).orElse(null);
        String correo = user != null ? user.correo() : "";
        String estado = user != null ? user.estado() : "inactivo";
        return new TeacherDetailResponse(
                teacherId, nombre, correo, estado, 0.0, 0, assignments, contrasenaTemporal
        );
    }

    private TeacherListResponse listResponse(TeacherRecord record) {
        AuthUser user = userRepository.findById(record.userId()).orElse(null);
        String nombre = user != null ? user.nombreCompleto() : "";
        String correo = user != null ? user.correo() : "";
        String estado = user != null ? user.estado() : "inactivo";
        return new TeacherListResponse(
                record.id(), record.userId(), nombre, correo, estado, 0.0, 0, record.assignments()
        );
    }

    @Override
    public boolean docenteHasSubjectAtLevel(long docenteId, long nivelId, long materiaId) {
        return teachers.values().stream()
                .filter(r -> r.userId() == docenteId)
                .flatMap(r -> r.assignments().stream())
                .anyMatch(a -> a.materiaId() == materiaId && a.nivelId() == nivelId);
    }

    private record TeacherRecord(long id, long userId, List<TeachingAssignment> assignments) {}
}
