package com.capvedu.service;

import com.capvedu.model.HealthStatus;
import com.capvedu.repository.HealthRepository;

import java.time.Instant;

public final class HealthService {
    private final HealthRepository repository;

    public HealthService(HealthRepository repository) {
        this.repository = repository;
    }

    public HealthStatus health(String environment) {
        return new HealthStatus(
                "ok",
                "capv-edu-backend",
                environment,
                repository.databaseStatus(),
                Instant.now()
        );
    }
}
