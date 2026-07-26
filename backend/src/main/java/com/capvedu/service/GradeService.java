package com.capvedu.service;

import com.capvedu.dto.GradeRequest;
import com.capvedu.dto.GradeResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.repository.GradeRepository;
import com.capvedu.repository.ReservationRepository;
import com.capvedu.service.rules.RatingRules;
import io.javalin.http.HttpStatus;

import java.util.List;

public final class GradeService {
    private final GradeRepository gradeRepository;
    private final ReservationRepository classRepository;

    public GradeService(GradeRepository gradeRepository, ReservationRepository classRepository) {
        this.gradeRepository = gradeRepository;
        this.classRepository = classRepository;
    }

    public GradeResponse rate(long estudianteId, GradeRequest request) {
        var clase = classRepository.findById(request.claseId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Clase no encontrada."));

        if (clase.estudianteId() != estudianteId) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Solo puedes calificar tus propias clases.");
        }

        boolean sessionCompleted = "completada".equals(clase.estado());
        boolean alreadyRated = gradeRepository.findByClaseId(request.claseId()).isPresent();

        RatingRules.validate(sessionCompleted, alreadyRated, request.estrellas());

        return gradeRepository.create(request.claseId(), estudianteId, request.estrellas(), request.comentario());
    }

    public List<GradeResponse> listAll() {
        return gradeRepository.listAll();
    }

    public List<GradeResponse> listMine(long userId, String role) {
        if ("ESTUDIANTE".equals(role)) {
            return gradeRepository.listByEstudiante(userId);
        }
        return gradeRepository.listByDocente(userId);
    }
}
