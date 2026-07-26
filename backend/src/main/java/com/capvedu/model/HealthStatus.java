package com.capvedu.model;

import java.time.Instant;

public record HealthStatus(
        String status,
        String application,
        String environment,
        String database,
        Instant timestamp
) {}
