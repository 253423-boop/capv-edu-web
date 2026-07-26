package com.capvedu.repository;

import com.capvedu.dto.TransferDataResponse;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryTransferDataRepository implements TransferDataRepository {
    private final AtomicLong sequence = new AtomicLong(0);
    private TransferDataRecord active;

    public InMemoryTransferDataRepository(boolean seedDemoData) {
        if (seedDemoData) {
            active = new TransferDataRecord(
                    sequence.incrementAndGet(),
                    "Banco Prueba",
                    "CAPV EDU S.A. de C.V.",
                    "123456789012345678",
                    "012345678901234567"
            );
        }
    }

    @Override
    public Optional<TransferDataResponse> findActive() {
        if (active == null) {
            return Optional.empty();
        }
        return Optional.of(toResponse(active));
    }

    @Override
    public synchronized TransferDataResponse save(String banco, String titular, String cuenta, String clabe) {
        if (active == null) {
            active = new TransferDataRecord(sequence.incrementAndGet(), banco.trim(), titular.trim(), cuenta.trim(), clabe.trim());
        } else {
            active = new TransferDataRecord(active.id(), banco.trim(), titular.trim(), cuenta.trim(), clabe.trim());
        }
        return toResponse(active);
    }

    private TransferDataResponse toResponse(TransferDataRecord r) {
        return new TransferDataResponse(r.id(), r.banco(), r.titular(), r.cuenta(), r.clabe());
    }

    private record TransferDataRecord(long id, String banco, String titular, String cuenta, String clabe) {}
}
