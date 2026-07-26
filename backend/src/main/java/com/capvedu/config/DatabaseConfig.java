package com.capvedu.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DatabaseConfig {
    private DatabaseConfig() {}

    public static HikariDataSource createDataSource(AppConfig config) {
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(config.dbUrl());
        hikari.setUsername(config.dbUser());
        hikari.setPassword(config.dbPassword());
        hikari.setMaximumPoolSize(config.dbPoolMax());
        hikari.setMinimumIdle(config.dbPoolMin());
        hikari.setConnectionTimeout(config.dbConnectionTimeoutMs());
        hikari.setPoolName("capv-edu-pool");
        hikari.setAutoCommit(true);
        hikari.addDataSourceProperty("useUnicode", "true");
        hikari.addDataSourceProperty("characterEncoding", "UTF-8");
        hikari.addDataSourceProperty("serverTimezone", "UTC");
        return new HikariDataSource(hikari);
    }
}
