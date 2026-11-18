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

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

}
