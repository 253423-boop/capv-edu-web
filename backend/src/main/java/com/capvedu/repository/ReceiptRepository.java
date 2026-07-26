package com.capvedu.repository;

import com.capvedu.dto.ReceiptResponse;

import java.util.List;
import java.util.Optional;

public interface ReceiptRepository {
    ReceiptResponse create(long compraId, String archivoRuta, String archivoNombre, String mimeType, long tamanoBytes);

    Optional<ReceiptResponse> findById(long id);

    Optional<String> findStorageKeyById(long id);

    List<ReceiptResponse> listByCompra(long compraId);

    List<ReceiptResponse> listPending();

    List<ReceiptResponse> listAll();

    ReceiptResponse updateStatus(long id, String estado, String motivoRechazo);
}
