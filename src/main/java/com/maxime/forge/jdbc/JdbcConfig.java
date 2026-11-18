package com.maxime.forge.jdbc;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JdbcConfig {

    @Bean
    public ConnectionFactory connectionFactory(
            @Value("${POSTGRES_DB}") String database,
            @Value("${POSTGRES_USER}") String user,
            @Value("${POSTGRES_PASSWORD}") String password) {
        return new ConnectionFactory("jdbc:postgresql://localhost:5432/" + database, user, password);
    }
}
