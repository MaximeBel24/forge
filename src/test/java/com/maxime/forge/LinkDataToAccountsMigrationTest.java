package com.maxime.forge;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// La V7 rejouée sur une base qui a vécu : une base à part, arrêtée à la V6, avec des données d'avant les comptes.
@IntegrationTest
class LinkDataToAccountsMigrationTest {

    private static final String ADMIN_ID = "00000000-0000-0000-0000-00000000000a";
    private static final String WORKOUT_ID = "00000000-0000-0000-0000-0000000000b1";
    private static final String EXERCISE_ID = "00000000-0000-0000-0000-0000000000c1";

    @Autowired
    private PostgreSQLContainer postgres;

    @Autowired
    private JdbcClient jdbcClient;

    private JdbcClient oldDatabase;

    @BeforeEach
    void createOldDatabase() {
        jdbcClient.sql("DROP DATABASE IF EXISTS forge_v6").update();
        jdbcClient.sql("CREATE DATABASE forge_v6").update();
        oldDatabase = JdbcClient.create(dataSource());
        migrateTo("6");
    }

    private DriverManagerDataSource dataSource() {
        String url = postgres.getJdbcUrl().replace("/forge_test", "/forge_v6");
        return new DriverManagerDataSource(url, postgres.getUsername(), postgres.getPassword());
    }

    private void migrateTo(String version) {
        Flyway.configure()
                .dataSource(dataSource())
                .target(version)
                .load()
                .migrate();
    }

    private void insertAWorkoutFromBeforeAccounts() {
        oldDatabase.sql("INSERT INTO exercises (id, name, muscle_group) VALUES (:id::uuid, 'Squat', 'LEGS')")
                .param("id", EXERCISE_ID).update();
        oldDatabase.sql("""
                        INSERT INTO workouts (id, workout_date, workout_type, status)
                        VALUES (:id::uuid, DATE '2026-11-23', 'LEGS', 'FINISHED')
                        """)
                .param("id", WORKOUT_ID).update();
    }

    private void insertAccount(String id, String username, String role) {
        oldDatabase.sql("INSERT INTO accounts (id, username, password_hash, role) VALUES (:id::uuid, :username, 'x', :role)")
                .param("id", id).param("username", username).param("role", role).update();
    }

    private List<String> appliedVersions() {
        return oldDatabase.sql("SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank")
                .query(String.class).list();
    }

    @Test
    void givesOldWorkoutsToTheAdmin() {
        insertAWorkoutFromBeforeAccounts();
        insertAccount(ADMIN_ID, "admin", "ADMIN");
        insertAccount("00000000-0000-0000-0000-00000000000b", "julien", "USER");

        migrateTo("7");

        assertEquals(ADMIN_ID, oldDatabase.sql("SELECT account_id::text FROM workouts WHERE id = :id::uuid")
                .param("id", WORKOUT_ID).query(String.class).single());
        // Les exercices d'avant forment le catalogue : owner_id reste vide.
        assertEquals(1, oldDatabase.sql("SELECT count(*) FROM exercises WHERE owner_id IS NULL")
                .query(Integer.class).single());
    }

    @Test
    void stopsWhenNoAdminCanReceiveTheWorkouts() {
        insertAWorkoutFromBeforeAccounts();
        insertAccount("00000000-0000-0000-0000-00000000000b", "julien", "USER");

        FlywayException e = assertThrows(FlywayException.class, () -> migrateTo("7"));

        assertTrue(e.getMessage().contains("V7 : la base contient des séances, mais aucun compte ADMIN pour les recevoir."),
                e.getMessage());
        // PostgreSQL annule toute la migration : ni la colonne, ni la ligne dans l'historique.
        assertEquals(List.of("1", "2", "3", "4", "5", "6"), appliedVersions());
        assertEquals(0, oldDatabase.sql("""
                        SELECT count(*) FROM information_schema.columns
                        WHERE table_name = 'workouts' AND column_name = 'account_id'
                        """).query(Integer.class).single());
    }

    @Test
    void passesOnAnEmptyDatabase() {
        // Une installation neuve : Flyway passe avant AdminAccountInitializer, il n'y a encore aucun compte.
        migrateTo("7");

        assertEquals(List.of("1", "2", "3", "4", "5", "6", "7"), appliedVersions());
    }
}
