package com.maxime.forge.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public class ConnectionFactory {

    private final String url;
    private final String user;
    private final String password;

    public ConnectionFactory(String url, String user, String password) {
        this.url = Objects.requireNonNull(url, "url est obligatoire");
        this.user = Objects.requireNonNull(user, "user est obligatoire");
        this.password = Objects.requireNonNull(password, "password est obligatoire");
    }

    public static ConnectionFactory fromEnvironment(String database) {
        Objects.requireNonNull(database, "database est obligatoire");
        return new ConnectionFactory(
                "jdbc:postgresql://localhost:5432/" + database,
                requiredEnv("POSTGRES_USER"),
                requiredEnv("POSTGRES_PASSWORD"));
    }

    public static ConnectionFactory fromEnvironment() {
        return fromEnvironment(requiredEnv("POSTGRES_DB"));
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variable d'environnement manquante : " + name);
        }
        return value;
    }

}
