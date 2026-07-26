package com.capvedu.repository;

import com.capvedu.dto.TransferDataResponse;

import java.util.Optional;

public interface TransferDataRepository {
    Optional<TransferDataResponse> findActive();

    TransferDataResponse save(String banco, String titular, String cuenta, String clabe);
}
