package com.capvedu.middleware;

import com.capvedu.config.AppConfig;
import io.javalin.http.Context;

public final class CorsMiddleware {
    private CorsMiddleware() {}

    public static void apply(Context context, AppConfig config) {
        String origin = context.header("Origin");
        if (origin != null && config.allowedOrigins().contains(origin)) {
            context.header("Access-Control-Allow-Origin", origin);
            context.header("Vary", "Origin");
            context.header("Access-Control-Allow-Credentials", "true");
            context.header("Access-Control-Allow-Headers", "Authorization, Content-Type, X-Request-Id");
            context.header("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
            context.header("Access-Control-Max-Age", "600");
        }
    }
}
