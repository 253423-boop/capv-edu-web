package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.TeacherDashboardService;
import io.javalin.http.Context;

public final class TeacherPortalController {
    private final TeacherDashboardService dashboardService;

    public TeacherPortalController(TeacherDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    public void dashboard(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "DASHBOARD_DOCENTE",
                "Dashboard obtenido.",
                dashboardService.getDashboard(principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }
}
