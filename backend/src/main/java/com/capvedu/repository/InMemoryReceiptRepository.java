package com.capvedu.repository;

import com.capvedu.dto.ReceiptResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryReceiptRepository implements ReceiptRepository {
    private final AtomicLong sequence = new AtomicLong(0);
    private final Map<Long, ReceiptRecord> receipts = new ConcurrentHashMap<>();

    @Override
    public synchronized ReceiptResponse create(long compraId, String archivoRuta, String archivoNombre, String mimeType, long tamanoBytes) {
        long id = sequence.incrementAndGet();
        ReceiptRecord record = new ReceiptRecord(id, compraId, archivoRuta, archivoNombre, mimeType, tamanoBytes, "pendiente", null, Instant.now());
        receipts.put(id, record);
        return toResponse(record);
    }

    @Override
    public Optional<ReceiptResponse> findById(long id) {
        return Optional.ofNullable(receipts.get(id)).map(this::toResponse);
    }

    @Override
    public Optional<String> findStorageKeyById(long id) {
        return Optional.ofNullable(receipts.get(id)).map(ReceiptRecord::archivoRuta);
    }

    @Override
    public List<ReceiptResponse> listByCompra(long compraId) {
        return receipts.values().stream()
                .filter(r -> r.compraId() == compraId)
                .sorted(Comparator.comparing(ReceiptRecord::creadoEn).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<ReceiptResponse> listPending() {
        return receipts.values().stream()
                .filter(r -> "pendiente".equals(r.estado()))
                .sorted(Comparator.comparing(ReceiptRecord::creadoEn))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<ReceiptResponse> listAll() {
        return receipts.values().stream()
                .sorted(Comparator.comparing(ReceiptRecord::creadoEn).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Override
    public synchronized ReceiptResponse updateStatus(long id, String estado, String motivoRechazo) {
        ReceiptRecord current = receipts.get(id);
        if (current == null) {
            return null;
        }
        ReceiptRecord updated = new ReceiptRecord(
                current.id(), current.compraId(), current.archivoRuta(), current.archivoNombre(),
                current.mimeType(), current.tamanoBytes(), estado, motivoRechazo, current.creadoEn()
        );
        receipts.put(id, updated);
        return toResponse(updated);
    }

    private ReceiptResponse toResponse(ReceiptRecord r) {
        return new ReceiptResponse(r.id(), r.compraId(), r.archivoNombre(), r.mimeType(), r.tamanoBytes(), r.estado(), r.motivoRechazo(), r.creadoEn(), null);
    }

    private record ReceiptRecord(long id, long compraId, String archivoRuta, String archivoNombre, String mimeType, long tamanoBytes, String estado, String motivoRechazo, Instant creadoEn) {}
}
