package com.capvedu.service;

import com.capvedu.dto.ReservationRequest;
import com.capvedu.dto.ReservationResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.repository.AvailabilityRepository;
import com.capvedu.repository.GradeRepository;
import com.capvedu.repository.PackageRepository;
import com.capvedu.repository.ReservationRepository;
import com.capvedu.service.rules.ReservationRules;
import io.javalin.http.HttpStatus;

import java.time.Instant;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ReservationService {
    private final ReservationRepository repository;
    private final AvailabilityRepository availabilityRepository;
    private final PackageRepository packageRepository;
    private final GradeRepository gradeRepository;

    private static final Set<String> ALLOWED_TRANSITIONS = Set.of(
            "solicitada->confirmada", "solicitada->rechazada", "solicitada->cancelada",
            "confirmada->confirmada", "confirmada->cancelada", "confirmada->no_asistio"
    );
    private static final Set<String> STUDENT_ALLOWED = Set.of("cancelada");
    private static final Set<String> TEACHER_ADMIN_ALLOWED = Set.of("confirmada", "rechazada", "cancelada", "no_asistio");

    public ReservationService(ReservationRepository repository, AvailabilityRepository availabilityRepository, PackageRepository packageRepository, GradeRepository gradeRepository) {
        this.repository = repository;
        this.availabilityRepository = availabilityRepository;
        this.packageRepository = packageRepository;
        this.gradeRepository = gradeRepository;
    }

    public ReservationResponse create(long estudianteId, ReservationRequest request) {
        boolean pendingRating = repository.listByEstudiante(estudianteId).stream()
                .filter(clase -> "completada".equals(clase.estado()))
                .anyMatch(clase -> gradeRepository.findByClaseId(clase.id()).isEmpty());
        if (pendingRating) {
            throw new ApiException(HttpStatus.CONFLICT, "CALIFICACION_PENDIENTE",
                    "Califica la sesión completada antes de reservar otra clase.");
        }
        var disponibilidad = availabilityRepository.findById(request.disponibilidadId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Disponibilidad no encontrada."));

        var purchases = packageRepository.listPurchasesByStudent(estudianteId);
        boolean hasActivePackage = !purchases.isEmpty();
        int remainingSessions = packageRepository.getStudentSessionBalance(estudianteId);
        boolean availabilityFree = !repository.existsActiveReservation(request.disponibilidadId());

        ReservationRules.validateCanReserve(
                hasActivePackage, remainingSessions, availabilityFree, disponibilidad.fechaInicio()
        );

        var purchase = purchases.get(0);
        try {
            return repository.create(request.disponibilidadId(), estudianteId, purchase.id(), purchase.paqueteNombre());
        } catch (IllegalArgumentException exception) {
            String msg = exception.getMessage();
            if ("DISPONIBILIDAD_NO_ENCONTRADA".equals(msg)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Disponibilidad no encontrada.");
            }
            if ("SIN_SESIONES_DISPONIBLES".equals(msg)) {
                throw new ApiException(HttpStatus.CONFLICT, "SIN_SESIONES_DISPONIBLES", "No tienes créditos disponibles.");
            }
            throw new ApiException(HttpStatus.CONFLICT, "DISPONIBILIDAD_OCUPADA", "El horario ya no está disponible.");
        }
    }

    public ReservationResponse findById(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Reserva no encontrada."));
    }

    public List<ReservationResponse> listAll() {
        return repository.listAll();
    }

    public List<ReservationResponse> listMine(long userId, String role) {
        if ("ESTUDIANTE".equals(role)) {
            return repository.listByEstudiante(userId);
        }
        return repository.listByDocente(userId);
    }

    public ReservationResponse updateStatus(long id, String nuevoEstado, String urlSesion, long actorId, String actorRole, boolean ownsReservation, boolean ownsDisponibilidad) {
        var reservation = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Reserva no encontrada."));

        String estadoActual = reservation.estado();
        String transition = estadoActual + "->" + nuevoEstado;

        if (!ALLOWED_TRANSITIONS.contains(transition)) {
            throw new ApiException(HttpStatus.CONFLICT, "TRANSICION_INVALIDA",
                    "No se puede cambiar de " + estadoActual + " a " + nuevoEstado + ".");
        }

        if ("ESTUDIANTE".equals(actorRole)) {
            if (!ownsReservation) {
                throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "No puedes modificar una reserva que no te pertenece.");
            }
            if (!STUDENT_ALLOWED.contains(nuevoEstado)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Los estudiantes solo pueden cancelar sus reservas.");
            }
        } else if ("DOCENTE".equals(actorRole)) {
            if (!ownsDisponibilidad) {
                throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "No puedes modificar una reserva que no te pertenece.");
            }
            if (!TEACHER_ADMIN_ALLOWED.contains(nuevoEstado)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Acción no permitida para tu rol.");
            }
        }

        String meetingUrl = "confirmada".equals(nuevoEstado) ? validateMeetingUrl(urlSesion) : null;
        ReservationResponse updated;
        try {
            updated = "no_asistio".equals(nuevoEstado)
                    ? repository.markNoShow(id, actorId)
                    : repository.updateStatus(id, nuevoEstado, meetingUrl);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "SIN_SESIONES_DISPONIBLES", "No fue posible consumir el crédito de la clase.");
        }
        if (updated == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Reserva no encontrada.");
        }

        return updated;
    }

    private String validateMeetingUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA", "Revisa los campos enviados.",
                    Map.of("urlSesion", "Campo obligatorio al confirmar una clase"));
        }
        if (value.trim().length() > 2048) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA", "Revisa los campos enviados.",
                    Map.of("urlSesion", "No puede exceder 2048 caracteres"));
        }
        try {
            URI uri = URI.create(value.trim());
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean supportedPlatform = "meet.google.com".equals(host) || "zoom.us".equals(host) || host.endsWith(".zoom.us");
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || !supportedPlatform) {
                throw new IllegalArgumentException();
            }
            return uri.toString();
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDACION_FALLIDA", "Revisa los campos enviados.",
                    Map.of("urlSesion", "Debe ser un enlace válido de Google Meet o Zoom"));
        }
    }

    public ReservationResponse start(long id, long actorId) {
        var clase = findById(id);
        if (clase.docenteId() != actorId) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "No puedes iniciar una clase que no te pertenece.");
        }
        if (!"confirmada".equals(clase.estado())) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_NO_CONFIRMADA", "La clase debe estar confirmada antes de iniciarse.");
        }
        try {
            return repository.start(id, actorId);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_NO_CONFIRMADA", "La clase debe estar confirmada antes de iniciarse.");
        }
    }

    public ReservationResponse finish(long id, long actorId) {
        var clase = findById(id);
        if (clase.docenteId() != actorId) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "No puedes finalizar una clase que no te pertenece.");
        }
        if (!"en_curso".equals(clase.estado())) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_NO_EN_CURSO", "La clase debe estar en curso para finalizarse.");
        }
        try {
            return repository.finish(id, actorId);
        } catch (IllegalArgumentException exception) {
            String code = "SIN_SESIONES_DISPONIBLES".equals(exception.getMessage())
                    ? "SIN_SESIONES_DISPONIBLES" : "CLASE_NO_EN_CURSO";
            throw new ApiException(HttpStatus.CONFLICT, code, "No fue posible finalizar la clase.");
        }
    }

    public ReservationResponse currentClass(long teacherId) {
        return repository.listByDocente(teacherId).stream()
                .filter(clase -> "en_curso".equals(clase.estado()) || "confirmada".equals(clase.estado()))
                .findFirst()
                .orElse(null);
    }
}
