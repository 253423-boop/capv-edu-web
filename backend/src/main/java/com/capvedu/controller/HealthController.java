package com.capvedu.controller;

import com.capvedu.config.AppConfig;
import com.capvedu.dto.ApiResponse;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.HealthService;
import io.javalin.http.Context;

public final class HealthController {
    private final AppConfig config;
    private final HealthService service;

    public HealthController(AppConfig config, HealthService service) {
        this.config = config;
        this.service = service;
    }

    public void health(Context context) {
        context.json(ApiResponse.ok(
                "SALUD_OK",
                "La API está disponible.",
                service.health(config.environment()),
                ErrorHandler.requestId(context)
        ));
    }
}
