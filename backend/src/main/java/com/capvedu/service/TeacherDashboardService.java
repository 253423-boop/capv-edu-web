package com.capvedu.service;

import com.capvedu.repository.AvailabilityRepository;
import com.capvedu.repository.GradeRepository;
import com.capvedu.repository.ReservationRepository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TeacherDashboardService {
    private final AvailabilityRepository availabilityRepository;
    private final ReservationRepository reservationRepository;
    private final GradeRepository gradeRepository;

    public TeacherDashboardService(AvailabilityRepository availabilityRepository,
                                   ReservationRepository reservationRepository,
                                   GradeRepository gradeRepository) {
        this.availabilityRepository = availabilityRepository;
        this.reservationRepository = reservationRepository;
        this.gradeRepository = gradeRepository;
    }

    public Map<String, Object> getDashboard(long docenteId) {
        Map<String, Object> data = new LinkedHashMap<>();

        var bloques = availabilityRepository.findByDocente(docenteId).stream()
                .filter(b -> b.fechaInicio().isAfter(Instant.now()))
                .toList();
        data.put("proximosBloques", bloques);

        var clases = reservationRepository.listByDocente(docenteId);
        var pendientes = clases.stream()
                .filter(r -> "solicitada".equals(r.estado()))
                .toList();
        data.put("solicitudesPendientes", pendientes);

        var claseActual = clases.stream()
                .filter(r -> "confirmada".equals(r.estado()) || "en_curso".equals(r.estado()))
                .findFirst().orElse(null);
        data.put("claseActual", claseActual);

        data.put("ultimasClases", clases.stream()
                .filter(r -> "completada".equals(r.estado()))
                .limit(5).toList());

        var calificaciones = gradeRepository.listByDocente(docenteId);
        double promedio = calificaciones.stream()
                .mapToInt(g -> g.estrellas())
                .average()
                .orElse(0.0);
        data.put("promedioCalificacion", promedio);

        return data;
    }
}
