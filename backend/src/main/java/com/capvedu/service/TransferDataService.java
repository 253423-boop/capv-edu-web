package com.capvedu.service;

import com.capvedu.dto.TransferDataRequest;
import com.capvedu.dto.TransferDataResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.repository.TransferDataRepository;
import io.javalin.http.HttpStatus;

public final class TransferDataService {
    private final TransferDataRepository repository;

    public TransferDataService(TransferDataRepository repository) {
        this.repository = repository;
    }

    public TransferDataResponse getActive() {
        return repository.findActive()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "No hay datos de transferencia configurados."));
    }

    public TransferDataResponse save(TransferDataRequest request) {
        return repository.save(request.banco(), request.titular(), request.cuenta(), request.clabe());
    }
}
