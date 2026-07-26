package com.capvedu.middleware;

import io.javalin.http.Context;

import java.util.UUID;

public final class RequestIdMiddleware {
    private RequestIdMiddleware() {}

    public static void apply(Context context) {
        String requestId = context.header("X-Request-Id");
        if (requestId == null || requestId.isBlank() || requestId.length() > 100) {
            requestId = UUID.randomUUID().toString();
        }
        context.attribute("requestId", requestId);
        context.header("X-Request-Id", requestId);
        context.header("X-Content-Type-Options", "nosniff");
        context.header("X-Frame-Options", "DENY");
        context.header("Referrer-Policy", "no-referrer");
        context.header("Cache-Control", "no-store");
    }
}
