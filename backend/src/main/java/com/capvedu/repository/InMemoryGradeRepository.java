package com.capvedu.repository;

import com.capvedu.dto.GradeResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryGradeRepository implements GradeRepository {
    private final AtomicLong sequence = new AtomicLong(0);
    private final Map<Long, GradeRecord> grades = new ConcurrentHashMap<>();
    private final ReservationRepository classRepository;
    private final UserRepository userRepository;

    public InMemoryGradeRepository(ReservationRepository classRepository, UserRepository userRepository) {
        this.classRepository = classRepository;
        this.userRepository = userRepository;
    }

    @Override
    public synchronized GradeResponse create(long claseId, long estudianteId, int estrellas, String comentario) {
        long id = sequence.incrementAndGet();
        GradeRecord record = new GradeRecord(id, claseId, estudianteId, estrellas, comentario, Instant.now());
        grades.put(id, record);
        return toResponse(record);
    }

    @Override
    public List<GradeResponse> listAll() {
        return grades.values().stream()
                .sorted(Comparator.comparing(GradeRecord::creadoEn).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<GradeResponse> listByEstudiante(long estudianteId) {
        return grades.values().stream()
                .filter(g -> g.estudianteId() == estudianteId)
                .sorted(Comparator.comparing(GradeRecord::creadoEn).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<GradeResponse> listByDocente(long docenteId) {
        return grades.values().stream()
                .filter(g -> {
                    var clase = classRepository.findById(g.claseId());
                    return clase.isPresent() && clase.get().docenteId() == docenteId;
                })
                .sorted(Comparator.comparing(GradeRecord::creadoEn).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Override
    public Optional<GradeResponse> findByClaseId(long claseId) {
        return grades.values().stream()
                .filter(g -> g.claseId() == claseId)
                .findFirst()
                .map(this::toResponse);
    }

    private GradeResponse toResponse(GradeRecord r) {
        String nombre = userRepository.findById(r.estudianteId())
                .map(u -> u.nombreCompleto()).orElse("Estudiante #" + r.estudianteId());
        return new GradeResponse(r.id(), r.claseId(), r.estudianteId(), nombre,
                r.estrellas(), r.comentario(), r.creadoEn());
    }

    private record GradeRecord(long id, long claseId, long estudianteId,
                                int estrellas, String comentario, Instant creadoEn) {}
}
