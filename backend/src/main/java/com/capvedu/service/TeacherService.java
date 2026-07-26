package com.capvedu.service;

import com.capvedu.dto.CreateTeacherRequest;
import com.capvedu.dto.PageResponse;
import com.capvedu.dto.TeacherDetailResponse;
import com.capvedu.dto.TeacherListResponse;
import com.capvedu.dto.TeachingAssignment;
import com.capvedu.dto.UpdateTeacherRequest;
import com.capvedu.exception.ApiException;
import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;
import com.capvedu.repository.DuplicateEmailException;
import com.capvedu.repository.TeacherRepository;
import com.capvedu.repository.UserRepository;
import com.capvedu.security.PasswordService;
import io.javalin.http.HttpStatus;

import java.util.List;
import java.util.Map;

public final class TeacherService {
    private final UserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordService passwordService;
    public TeacherService(UserRepository userRepository, TeacherRepository teacherRepository, PasswordService passwordService) {
        this.userRepository = userRepository;
        this.teacherRepository = teacherRepository;
        this.passwordService = passwordService;
    }

    public TeacherDetailResponse createTeacher(CreateTeacherRequest request) {
        String password = request.contrasena().trim();
        if (userRepository.findByNormalizedEmail(request.correo()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "CORREO_YA_REGISTRADO", "El correo ya está registrado.");
        }
        try {
            AuthUser user = userRepository.createUser(
                    request.nombreCompleto(),
                    request.correo(),
                    passwordService.hash(password),
                    Role.DOCENTE
            );
            TeacherDetailResponse detail = teacherRepository.createTeacher(
                    user.id(),
                    user.nombreCompleto(),
                    request.asignaciones()
            );
            return new TeacherDetailResponse(
                    detail.id(), detail.nombreCompleto(), detail.correo(), detail.estado(),
                    detail.promedioCalificacion(), detail.numeroCalificaciones(),
                    detail.materias(), null
            );
        } catch (DuplicateEmailException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "CORREO_YA_REGISTRADO", "El correo ya está registrado.");
        }
    }

    public PageResponse<TeacherListResponse> listTeachers(String nombre, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        List<TeacherListResponse> items = teacherRepository.listTeachers(nombre, safePage, safeSize);
        int totalItems = teacherRepository.countTeachers(nombre);
        int totalPages = (int) Math.ceil((double) totalItems / safeSize);
        return new PageResponse<>(items, safePage, safeSize, totalItems, totalPages);
    }

    public TeacherDetailResponse findTeacherById(long id) {
        TeacherDetailResponse detail = teacherRepository.findTeacherById(id).orElse(null);
        if (detail == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Docente no encontrado.");
        }
        return detail;
    }

    public TeacherDetailResponse updateTeacher(long id, UpdateTeacherRequest request) {
        if (!teacherRepository.teacherExists(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Docente no encontrado.");
        }
        TeacherDetailResponse updated = teacherRepository.updateTeacher(id, request.nombreCompleto(), request.asignaciones());
        if (updated == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Docente no encontrado.");
        }
        return updated;
    }

    public void validateAssignments(List<com.capvedu.dto.SubjectLevelAssignment> assignments) {
        if (assignments == null || assignments.isEmpty()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("asignaciones", "Debe incluir al menos una materia-nivel")
            );
        }
    }
}
