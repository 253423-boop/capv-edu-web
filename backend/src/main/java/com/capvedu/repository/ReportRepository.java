package com.capvedu.repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface ReportRepository {
    Map<String, Object> operativos();

    List<Map<String, Object>> demandaMateria(Instant desde, Instant hasta);

    List<Map<String, Object>> demandaNivel(Instant desde, Instant hasta);

    List<Map<String, Object>> horariosSolicitados(Instant desde, Instant hasta);

    List<Map<String, Object>> sesionesPorDocente(Instant desde, Instant hasta);

    List<Map<String, Object>> docentesMejorCalificados(int limite, Instant desde, Instant hasta);

    List<Map<String, Object>> paquetesMasSeleccionados(Instant desde, Instant hasta);

    List<Map<String, Object>> comprobantesPorEstado();

    List<Map<String, Object>> reservasPorEstado(Instant desde, Instant hasta);

    List<Map<String, Object>> sesionesPorPeriodo(Instant desde, Instant hasta);
}
