package com.capvedu.repository;

import com.capvedu.dto.AvailabilityResponse;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AvailabilityRepository {
    AvailabilityResponse create(long docenteId, Instant fechaInicio, Instant fechaFin);

    Optional<AvailabilityResponse> findById(long id);

    List<AvailabilityResponse> findByDocente(long docenteId);

    List<AvailabilityResponse> search(Long nivelId, Long materiaId, Long docenteId, Instant desde, Instant hasta);

    boolean delete(long id);

    boolean existsOverlap(long docenteId, Instant fechaInicio, Instant fechaFin, Long excludeId);

    boolean docenteHasSubjectAtLevel(long docenteId, long nivelId, long materiaId);
}