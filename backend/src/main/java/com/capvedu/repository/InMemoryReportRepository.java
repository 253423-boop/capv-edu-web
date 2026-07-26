package com.capvedu.repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class InMemoryReportRepository implements ReportRepository {
    @Override
    public Map<String, Object> operativos() {
        return Map.of(
                "totalEstudiantes", 0,
                "totalDocentes", 0,
                "totalReservas", 0,
                "totalSesionesCompletadas", 0,
                "totalIngresos", 0.0
        );
    }

    @Override
    public List<Map<String, Object>> demandaMateria(Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> demandaNivel(Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> horariosSolicitados(Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> sesionesPorDocente(Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> docentesMejorCalificados(int limite, Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> paquetesMasSeleccionados(Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> comprobantesPorEstado() {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> reservasPorEstado(Instant desde, Instant hasta) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> sesionesPorPeriodo(Instant desde, Instant hasta) {
        return List.of();
    }
}
