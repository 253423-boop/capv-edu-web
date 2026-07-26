package com.capvedu.service;

import com.capvedu.dto.AvailabilityRequest;
import com.capvedu.dto.AvailabilityResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.repository.AvailabilityRepository;
import com.capvedu.repository.ReservationRepository;
import com.capvedu.model.Role;
import io.javalin.http.HttpStatus;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class AvailabilityService {
    private final AvailabilityRepository repository;
    private final ReservationRepository reservationRepository;

    public AvailabilityService(AvailabilityRepository repository, ReservationRepository reservationRepository) {
        this.repository = repository;
        this.reservationRepository = reservationRepository;
    }

    public AvailabilityResponse create(AvailabilityRequest request, long actorId) {
        long docenteId = request.docenteId() != null ? request.docenteId() : actorId;
        Instant fechaInicio = parseInstant(request.fechaInicio(), "fechaInicio");
        Instant fechaFin = parseInstant(request.fechaFin(), "fechaFin");

        if (!fechaFin.isAfter(fechaInicio)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    java.util.Map.of("fechaFin", "Debe ser posterior a fechaInicio"));
        }
        if (!fechaInicio.isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    java.util.Map.of("fechaInicio", "Debe ser una fecha futura"));
        }
        if (repository.existsOverlap(docenteId, fechaInicio, fechaFin, null)) {
            throw new ApiException(HttpStatus.CONFLICT, "TRASLAPE_HORARIO",
                    "El docente ya tiene una disponibilidad en ese horario.");
        }
        try {
            return repository.create(docenteId, fechaInicio, fechaFin);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "TRASLAPE_HORARIO",
                    "El docente ya tiene una disponibilidad en ese horario.");
        }
    }

    public List<AvailabilityResponse> findByDocente(long docenteId) {
        return repository.findByDocente(docenteId);
    }

    public List<AvailabilityResponse> searchFree(Long nivelId, Long materiaId, Long docenteId, Instant desde, Instant hasta) {
        return repository.search(nivelId, materiaId, docenteId, desde, hasta).stream()
                .filter(av -> !reservationRepository.existsActiveReservation(av.id()))
                .toList();
    }

    public void delete(long id, long actorId, Role actorRole) {
        var availability = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Disponibilidad no encontrada."));
        if (actorRole != Role.ADMINISTRADOR && availability.docenteId() != actorId) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "No puedes eliminar una disponibilidad que no te pertenece.");
        }
        if (!repository.delete(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Disponibilidad no encontrada.");
        }
    }

    private Instant parseInstant(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    java.util.Map.of(field, "Campo obligatorio"));
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException exception) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA",
                    "Formato de fecha inválido.",
                    java.util.Map.of(field, "Debe ser una fecha ISO-8601 válida"));
        }
    }
}