package com.capvedu.service;

import com.capvedu.repository.GradeRepository;
import com.capvedu.repository.PackageRepository;
import com.capvedu.repository.ReservationRepository;

import java.util.LinkedHashMap;
import java.util.Map;

public final class StudentDashboardService {
    private final PackageRepository packageRepository;
    private final ReservationRepository reservationRepository;
    private final GradeRepository gradeRepository;

    public StudentDashboardService(PackageRepository packageRepository, ReservationRepository reservationRepository,
                                   GradeRepository gradeRepository) {
        this.packageRepository = packageRepository;
        this.reservationRepository = reservationRepository;
        this.gradeRepository = gradeRepository;
    }

    public Map<String, Object> getDashboard(long estudianteId) {
        Map<String, Object> data = new LinkedHashMap<>();

        var paqueteActivo = packageRepository.listPurchasesByStudent(estudianteId).stream()
                .filter(purchase -> "activa".equals(purchase.estado()))
                .findFirst().orElse(null);
        data.put("paqueteActivo", paqueteActivo);
        data.put("saldoSesiones", paqueteActivo == null
                ? 0
                : packageRepository.getAvailableSessionsForPurchase(paqueteActivo.id()));

        var clases = reservationRepository.listByEstudiante(estudianteId);
        data.put("proximaClase", clases.stream()
                .filter(r -> "confirmada".equals(r.estado()) || "en_curso".equals(r.estado()))
                .findFirst().orElse(null));

        data.put("ultimasClases", clases.stream()
                .filter(r -> "completada".equals(r.estado()))
                .limit(5).toList());

        var calificaciones = gradeRepository.listByEstudiante(estudianteId);
        data.put("ultimasCalificaciones", calificaciones.stream().limit(5).toList());

        return data;
    }
}
