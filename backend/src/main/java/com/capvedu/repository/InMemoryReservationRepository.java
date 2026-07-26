package com.capvedu.repository;

import com.capvedu.dto.ReservationResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryReservationRepository implements ReservationRepository {
    private final AtomicLong sequence = new AtomicLong(0);
    private final Map<Long, ReservationRecord> reservations = new ConcurrentHashMap<>();
    private final AvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;
    private final PackageRepository packageRepository;

    public InMemoryReservationRepository(AvailabilityRepository availabilityRepository, UserRepository userRepository, PackageRepository packageRepository) {
        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
        this.packageRepository = packageRepository;
    }

    @Override
    public synchronized ReservationResponse create(long disponibilidadId, long estudianteId, long paqueteId, String paqueteNombre) {
        var disponibilidad = availabilityRepository.findById(disponibilidadId)
                .orElseThrow(() -> new IllegalArgumentException("DISPONIBILIDAD_NO_ENCONTRADA"));
        if (existsActiveReservation(disponibilidadId)) {
            throw new IllegalArgumentException("DISPONIBILIDAD_OCUPADA");
        }
        long id = sequence.incrementAndGet();
        ReservationRecord record = new ReservationRecord(
                id, disponibilidadId, estudianteId, paqueteId, paqueteNombre,
                "solicitada", null, null, null, Instant.now(), Instant.now()
        );
        reservations.put(id, record);
        return toResponse(record, disponibilidad.docenteId());
    }

    @Override
    public Optional<ReservationResponse> findById(long id) {
        return Optional.ofNullable(reservations.get(id)).map(this::toResponseWithDisponibilidad);
    }

    @Override
    public List<ReservationResponse> listAll() {
        return reservations.values().stream()
                .sorted(Comparator.comparing(ReservationRecord::creadoEn).reversed())
                .map(this::toResponseWithDisponibilidad)
                .toList();
    }

    @Override
    public List<ReservationResponse> listByEstudiante(long estudianteId) {
        return reservations.values().stream()
                .filter(r -> r.estudianteId() == estudianteId)
                .sorted(Comparator.comparing(ReservationRecord::creadoEn).reversed())
                .map(this::toResponseWithDisponibilidad)
                .toList();
    }

    @Override
    public List<ReservationResponse> listByDocente(long docenteId) {
        return reservations.values().stream()
                .filter(r -> {
                    var d = availabilityRepository.findById(r.disponibilidadId());
                    return d.isPresent() && d.get().docenteId() == docenteId;
                })
                .sorted(Comparator.comparing(ReservationRecord::creadoEn).reversed())
                .map(this::toResponseWithDisponibilidad)
                .toList();
    }

    @Override
    public synchronized ReservationResponse updateStatus(long id, String nuevoEstado, String urlSesion) {
        ReservationRecord current = reservations.get(id);
        if (current == null) {
            return null;
        }
        ReservationRecord updated = new ReservationRecord(
                current.id(), current.disponibilidadId(), current.estudianteId(),
                current.paqueteId(), current.paqueteNombre(),
                nuevoEstado, current.inicioReal(), current.finReal(),
                urlSesion != null ? urlSesion : current.urlSesion(), current.creadoEn(), Instant.now()
        );
        reservations.put(id, updated);
        return toResponseWithDisponibilidad(updated);
    }

    @Override
    public synchronized ReservationResponse markNoShow(long id, long actorId) {
        ReservationRecord current = reservations.get(id);
        if (current == null || !"confirmada".equals(current.estado())) return null;
        consumeSession(current.estudianteId());
        ReservationRecord updated = new ReservationRecord(
                current.id(), current.disponibilidadId(), current.estudianteId(),
                current.paqueteId(), current.paqueteNombre(), "no_asistio",
                current.inicioReal(), current.finReal(), current.urlSesion(), current.creadoEn(), Instant.now()
        );
        reservations.put(id, updated);
        return toResponseWithDisponibilidad(updated);
    }

    @Override
    public synchronized ReservationResponse start(long id, long actorId) {
        ReservationRecord current = reservations.get(id);
        if (current == null) return null;
        ReservationRecord updated = new ReservationRecord(
                current.id(), current.disponibilidadId(), current.estudianteId(),
                current.paqueteId(), current.paqueteNombre(), "en_curso",
                Instant.now(), null, current.urlSesion(), current.creadoEn(), Instant.now());
        reservations.put(id, updated);
        return toResponseWithDisponibilidad(updated);
    }

    @Override
    public synchronized ReservationResponse finish(long id, long actorId) {
        ReservationRecord current = reservations.get(id);
        if (current == null) return null;
        consumeSession(current.estudianteId());
        ReservationRecord updated = new ReservationRecord(
                current.id(), current.disponibilidadId(), current.estudianteId(),
                current.paqueteId(), current.paqueteNombre(), "completada",
                current.inicioReal(), Instant.now(), current.urlSesion(), current.creadoEn(), Instant.now());
        reservations.put(id, updated);
        return toResponseWithDisponibilidad(updated);
    }

    @Override
    public boolean existsActiveReservation(long disponibilidadId) {
        return reservations.values().stream()
                .anyMatch(r -> r.disponibilidadId() == disponibilidadId
                        && ("solicitada".equals(r.estado()) || "confirmada".equals(r.estado()) || "en_curso".equals(r.estado())));
    }

    private void consumeSession(long estudianteId) {
        int balance = packageRepository.getStudentSessionBalance(estudianteId);
        if (balance < 1) throw new IllegalArgumentException("SIN_SESIONES_DISPONIBLES");
        packageRepository.setStudentSessionBalance(estudianteId, balance - 1);
    }

    private ReservationResponse toResponseWithDisponibilidad(ReservationRecord r) {
        var d = availabilityRepository.findById(r.disponibilidadId());
        long docenteId = d.map(av -> av.docenteId()).orElse(0L);
        return toResponse(r, docenteId);
    }

    private ReservationResponse toResponse(ReservationRecord r, long docenteId) {
        String estudianteNombre = userRepository.findById(r.estudianteId())
                .map(u -> u.nombreCompleto())
                .orElse("Estudiante #" + r.estudianteId());
        String docenteNombre = userRepository.findById(docenteId)
                .map(u -> u.nombreCompleto())
                .orElse("Docente #" + docenteId);
        var d = availabilityRepository.findById(r.disponibilidadId());
        Instant fechaInicio = d.map(av -> av.fechaInicio()).orElse(null);
        Instant fechaFin = d.map(av -> av.fechaFin()).orElse(null);
        return new ReservationResponse(
                r.id(), r.disponibilidadId(), r.estudianteId(), estudianteNombre,
                docenteId, docenteNombre, r.paqueteId(), r.paqueteNombre(),
                0, "Materia", 0, "Nivel",
                fechaInicio, fechaFin, r.inicioReal(), r.finReal(), r.urlSesion(),
                r.estado(), r.creadoEn(), r.actualizadoEn()
        );
    }

    private record ReservationRecord(
            long id, long disponibilidadId, long estudianteId,
            long paqueteId, String paqueteNombre,
            String estado, Instant inicioReal, Instant finReal, String urlSesion,
            Instant creadoEn, Instant actualizadoEn
    ) {}
}
