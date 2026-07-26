package com.capvedu.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public final class JdbcHealthRepository implements HealthRepository {
    private final DataSource dataSource;

    public JdbcHealthRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public String databaseStatus() {
        if (dataSource == null) {
            return "no_configurada";
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1");
             ResultSet result = statement.executeQuery()) {
            return result.next() && result.getInt(1) == 1 ? "disponible" : "sin_respuesta";
        } catch (Exception exception) {
            return "no_disponible";
        }
    }
}
