package com.capvedu.repository;

import com.capvedu.dto.ReservationResponse;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository {
    ReservationResponse create(long disponibilidadId, long estudianteId, long paqueteId, String paqueteNombre);

    Optional<ReservationResponse> findById(long id);

    List<ReservationResponse> listAll();

    List<ReservationResponse> listByEstudiante(long estudianteId);

    List<ReservationResponse> listByDocente(long docenteId);

    ReservationResponse updateStatus(long id, String nuevoEstado, String urlSesion);

    ReservationResponse markNoShow(long id, long actorId);

    ReservationResponse start(long id, long actorId);

    ReservationResponse finish(long id, long actorId);

    boolean existsActiveReservation(long disponibilidadId);
}
