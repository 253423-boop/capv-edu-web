package com.capvedu.service;

import com.capvedu.dto.PageResponse;
import com.capvedu.dto.StudentListResponse;
import com.capvedu.dto.UpdateStudentRequest;
import com.capvedu.exception.ApiException;
import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;
import com.capvedu.repository.PackageRepository;
import com.capvedu.repository.UserRepository;
import io.javalin.http.HttpStatus;

import java.util.List;

public final class StudentService {
    private final UserRepository userRepository;
    private final PackageRepository packageRepository;

    public StudentService(UserRepository userRepository, PackageRepository packageRepository) {
        this.userRepository = userRepository;
        this.packageRepository = packageRepository;
    }

    public PageResponse<StudentListResponse> listStudents(String nombre, String correo, String estado, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        List<StudentListResponse> items = userRepository.listByRole(Role.ESTUDIANTE, nombre, correo, estado, safePage, safeSize)
                .stream()
                .map(this::toResponse)
                .toList();
        int totalItems = userRepository.countByRole(Role.ESTUDIANTE, nombre, correo, estado);
        int totalPages = (int) Math.ceil((double) totalItems / safeSize);
        return new PageResponse<>(items, safePage, safeSize, totalItems, totalPages);
    }

    public StudentListResponse findStudentById(long id) {
        AuthUser user = userRepository.findById(id)
                .filter(u -> u.rol() == Role.ESTUDIANTE)
                .orElse(null);
        if (user == null) {
            return null;
        }
        return toResponse(user);
    }

    public StudentListResponse updateStudent(long id, UpdateStudentRequest request) {
        AuthUser current = userRepository.findById(id)
                .filter(u -> u.rol() == Role.ESTUDIANTE)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Estudiante no encontrado."));
        AuthUser updated = request.nombreCompleto() == null || request.nombreCompleto().isBlank()
                ? current
                : userRepository.updateProfileName(id, request.nombreCompleto().trim());
        return toResponse(updated);
    }

    private StudentListResponse toResponse(AuthUser user) {
        var activePurchase = packageRepository.listPurchasesByStudent(user.id()).stream()
                .filter(purchase -> "activa".equals(purchase.estado()))
                .findFirst();
        int total = activePurchase.map(purchase -> purchase.sesionesSnapshot()).orElse(0);
        int available = activePurchase.map(purchase -> packageRepository.getAvailableSessionsForPurchase(purchase.id())).orElse(0);
        return new StudentListResponse(
                user.id(), user.nombreCompleto(), user.correo(), user.estado(),
                activePurchase.isPresent(), available, total
        );
    }
}
