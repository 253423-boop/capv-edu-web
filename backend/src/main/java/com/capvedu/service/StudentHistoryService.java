package com.capvedu.service;

import com.capvedu.repository.GradeRepository;
import com.capvedu.repository.ReservationRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StudentHistoryService {
    private final ReservationRepository reservationRepository;
    private final GradeRepository gradeRepository;

    public StudentHistoryService(ReservationRepository reservationRepository, GradeRepository gradeRepository) {
        this.reservationRepository = reservationRepository;
        this.gradeRepository = gradeRepository;
    }

    public Map<String, Object> getHistory(long userId, String role) {
        List<?> clases;
        List<?> calificaciones;

        if ("ESTUDIANTE".equals(role)) {
            clases = reservationRepository.listByEstudiante(userId);
            calificaciones = gradeRepository.listByEstudiante(userId);
        } else {
            clases = reservationRepository.listByDocente(userId);
            calificaciones = gradeRepository.listByDocente(userId);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("clases", clases);
        data.put("calificaciones", calificaciones);
        return data;
    }
}
