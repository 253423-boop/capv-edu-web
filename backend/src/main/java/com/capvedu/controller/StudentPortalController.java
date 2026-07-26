package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.StudentDashboardService;
import com.capvedu.service.StudentHistoryService;
import io.javalin.http.Context;

public final class StudentPortalController {
    private final StudentDashboardService dashboardService;
    private final StudentHistoryService historyService;

    public StudentPortalController(StudentDashboardService dashboardService, StudentHistoryService historyService) {
        this.dashboardService = dashboardService;
        this.historyService = historyService;
    }

    public void dashboard(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "DASHBOARD_ESTUDIANTE",
                "Dashboard obtenido.",
                dashboardService.getDashboard(principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void history(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "HISTORIAL_OBTENIDO",
                "Historial obtenido.",
                historyService.getHistory(principal.userId(), principal.role().name()),
                ErrorHandler.requestId(context)
        ));
    }
}