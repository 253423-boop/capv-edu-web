package com.capvedu.repository;

import com.capvedu.dto.GradeResponse;

import java.util.List;
import java.util.Optional;

public interface GradeRepository {
    GradeResponse create(long claseId, long estudianteId, int estrellas, String comentario);

    List<GradeResponse> listAll();

    List<GradeResponse> listByEstudiante(long estudianteId);

    List<GradeResponse> listByDocente(long docenteId);

    Optional<GradeResponse> findByClaseId(long claseId);
}
