package com.capvedu;

import com.capvedu.config.AppConfig;
import com.capvedu.config.AppServices;
import com.capvedu.config.RouteConfig;
import io.javalin.Javalin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class App {
    private static final Logger LOGGER = LoggerFactory.getLogger(App.class);

    private App() {}

    public static void main(String[] args) {
        AppConfig appConfig = AppConfig.fromEnvironment();
        AppServices services = AppServices.create(appConfig);

        Javalin app = Javalin.create(config -> {
            RouteConfig.register(config, appConfig, services);
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Cerrando CAPV EDU Backend");
            services.close();
        }));

        app.start(appConfig.port());
        LOGGER.info("CAPV EDU Backend listo en http://localhost:{}{}", appConfig.port(), appConfig.basePath());
    }
}
