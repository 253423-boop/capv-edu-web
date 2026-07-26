package com.capvedu.repository;

import com.capvedu.dto.AvailabilityResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryAvailabilityRepository implements AvailabilityRepository {
    private final AtomicLong sequence = new AtomicLong(0);
    private final Map<Long, AvailabilityRecord> availabilities = new ConcurrentHashMap<>();
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;

    public InMemoryAvailabilityRepository(TeacherRepository teacherRepository, UserRepository userRepository) {
        this.teacherRepository = teacherRepository;
        this.userRepository = userRepository;
    }

    @Override
    public synchronized AvailabilityResponse create(long docenteId, Instant fechaInicio, Instant fechaFin) {
        if (existsOverlap(docenteId, fechaInicio, fechaFin, null)) {
            throw new IllegalArgumentException("TRASLAPE_HORARIO");
        }
        long id = sequence.incrementAndGet();
        AvailabilityRecord record = new AvailabilityRecord(id, docenteId, fechaInicio, fechaFin, Instant.now(), null);
        availabilities.put(id, record);
        return toResponse(record);
    }

    @Override
    public Optional<AvailabilityResponse> findById(long id) {
        AvailabilityRecord r = availabilities.get(id);
        if (r == null || r.eliminadoEn() != null) {
            return Optional.empty();
        }
        return Optional.of(toResponse(r));
    }

    @Override
    public List<AvailabilityResponse> findByDocente(long docenteId) {
        return availabilities.values().stream()
                .filter(r -> r.docenteId() == docenteId && r.eliminadoEn() == null)
                .sorted(Comparator.comparing(AvailabilityRecord::fechaInicio))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<AvailabilityResponse> search(Long nivelId, Long materiaId, Long docenteId, Instant desde, Instant hasta) {
        return availabilities.values().stream()
                .filter(r -> r.eliminadoEn() == null)
                .filter(r -> docenteId == null || r.docenteId() == docenteId)
                .filter(r -> desde == null || !r.fechaFin().isBefore(desde))
                .filter(r -> hasta == null || !r.fechaInicio().isAfter(hasta))
                .filter(r -> nivelId == null || materiaId == null
                        || teacherRepository.docenteHasSubjectAtLevel(r.docenteId(), nivelId, materiaId))
                .sorted(Comparator.comparing(AvailabilityRecord::fechaInicio))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public synchronized boolean delete(long id) {
        AvailabilityRecord r = availabilities.get(id);
        if (r == null || r.eliminadoEn() != null) {
            return false;
        }
        availabilities.put(id, new AvailabilityRecord(
                r.id(), r.docenteId(), r.fechaInicio(), r.fechaFin(), r.creadoEn(), Instant.now()
        ));
        return true;
    }

    @Override
    public boolean existsOverlap(long docenteId, Instant fechaInicio, Instant fechaFin, Long excludeId) {
        return availabilities.values().stream()
                .filter(r -> r.docenteId() == docenteId && r.eliminadoEn() == null)
                .filter(r -> excludeId == null || r.id() != excludeId)
                .anyMatch(r -> r.fechaInicio().isBefore(fechaFin) && fechaInicio.isBefore(r.fechaFin()));
    }

    @Override
    public boolean docenteHasSubjectAtLevel(long docenteId, long nivelId, long materiaId) {
        return teacherRepository.docenteHasSubjectAtLevel(docenteId, nivelId, materiaId);
    }

    private AvailabilityResponse toResponse(AvailabilityRecord r) {
        String nombre = userRepository.findById(r.docenteId())
                .map(u -> u.nombreCompleto())
                .orElse("Docente #" + r.docenteId());
        return new AvailabilityResponse(r.id(), r.docenteId(), nombre, r.fechaInicio(), r.fechaFin(), true);
    }

    private record AvailabilityRecord(long id, long docenteId, Instant fechaInicio, Instant fechaFin, Instant creadoEn, Instant eliminadoEn) {}
}