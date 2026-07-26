package com.capvedu.service;

import com.capvedu.repository.ReportRepository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ReportService {
    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public Map<String, Object> operativos() {
        return reportRepository.operativos();
    }

    public Map<String, Object> summary(Instant desde, Instant hasta) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("operativos", operativos());
        summary.put("clasesEstado", reservasPorEstado(desde, hasta));
        summary.put("demandaMateria", demandaMateria(desde, hasta));
        summary.put("demandaNivel", demandaNivel(desde, hasta));
        summary.put("horarios", horariosSolicitados(desde, hasta));
        summary.put("docentesClases", sesionesPorDocente(desde, hasta));
        summary.put("docentesCalificados", docentesMejorCalificados(10, desde, hasta));
        summary.put("paquetesSeleccionados", paquetesMasSeleccionados(desde, hasta));
        return summary;
    }

    public List<Map<String, Object>> demandaMateria(Instant desde, Instant hasta) {
        return reportRepository.demandaMateria(desde, hasta);
    }

    public List<Map<String, Object>> demandaNivel(Instant desde, Instant hasta) {
        return reportRepository.demandaNivel(desde, hasta);
    }

    public List<Map<String, Object>> horariosSolicitados(Instant desde, Instant hasta) {
        return reportRepository.horariosSolicitados(desde, hasta);
    }

    public List<Map<String, Object>> sesionesPorDocente(Instant desde, Instant hasta) {
        return reportRepository.sesionesPorDocente(desde, hasta);
    }

    public List<Map<String, Object>> docentesMejorCalificados(int limite, Instant desde, Instant hasta) {
        return reportRepository.docentesMejorCalificados(limite, desde, hasta);
    }

    public List<Map<String, Object>> paquetesMasSeleccionados(Instant desde, Instant hasta) {
        return reportRepository.paquetesMasSeleccionados(desde, hasta);
    }

    public List<Map<String, Object>> comprobantesPorEstado() {
        return reportRepository.comprobantesPorEstado();
    }

    public List<Map<String, Object>> reservasPorEstado(Instant desde, Instant hasta) {
        return reportRepository.reservasPorEstado(desde, hasta);
    }

    public List<Map<String, Object>> sesionesPorPeriodo(Instant desde, Instant hasta) {
        return reportRepository.sesionesPorPeriodo(desde, hasta);
    }
}
