package com.maxime.forge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Le schéma tel que les migrations l'ont construit, lu dans les tables système de PostgreSQL.
@IntegrationTest
class DatabaseSchemaTest {

    @Autowired
    private JdbcClient jdbcClient;

    private List<String> columns(String table) {
        return jdbcClient.sql("""
                        SELECT column_name FROM information_schema.columns
                        WHERE table_schema = 'public' AND table_name = :table
                        ORDER BY ordinal_position
                        """)
                .param("table", table)
                .query(String.class)
                .list();
    }

    @Test
    void workoutsTableFollowsTheCode() {
        assertEquals(List.of("id", "workout_date", "workout_type", "status", "account_id"), columns("workouts"));
        assertEquals(List.of(), columns("workout_sessions"));           // l'ancienne table n'existe plus
    }

    @Test
    void setsPointToTheirWorkout() {
        List<String> setColumns = columns("set_entries");
        assertTrue(setColumns.contains("workout_id"), () -> "colonnes de set_entries : " + setColumns);
        assertFalse(setColumns.contains("session_id"), () -> "colonnes de set_entries : " + setColumns);
    }

    @Test
    void indexAndConstraintsFollowTheCode() {
        List<String> indexes = jdbcClient.sql("SELECT indexname FROM pg_indexes WHERE schemaname = 'public'")
                .query(String.class)
                .list();
        assertTrue(indexes.contains("one_workout_in_progress"), () -> "index : " + indexes);
        assertTrue(indexes.contains("workouts_pkey"), () -> "index : " + indexes);

        // Les NOT NULL (contype 'n') gardent leur nom d'origine : aucun message d'erreur ne le cite.
        List<String> oldNames = jdbcClient.sql("""
                        SELECT conname FROM pg_constraint
                        WHERE connamespace = 'public'::regnamespace AND contype <> 'n' AND conname LIKE '%session%'
                        """)
                .query(String.class)
                .list();
        assertEquals(List.of(), oldNames);
    }

    @Test
    void setsAreIndexedByExercise() {
        List<String> definitions = jdbcClient.sql("SELECT indexdef FROM pg_indexes WHERE indexname = 'set_entries_exercise_id_idx'")
                .query(String.class)
                .list();
        assertEquals(1, definitions.size(), "l'index set_entries_exercise_id_idx est introuvable");
        assertTrue(definitions.getFirst().endsWith("ON public.set_entries USING btree (exercise_id)"), definitions.getFirst());
    }

    @Test
    void accountsTableFollowsTheCode() {
        assertEquals(List.of("id", "username", "password_hash", "role"), columns("accounts"));

        List<String> indexes = jdbcClient.sql("SELECT indexname FROM pg_indexes WHERE tablename = 'accounts'")
                .query(String.class)
                .list();
        assertTrue(indexes.contains("accounts_username_key"), () -> "index : " + indexes);   // UNIQUE crée un index
    }

    private String indexDefinition(String indexName) {
        List<String> definitions = jdbcClient.sql("SELECT indexdef FROM pg_indexes WHERE indexname = :name")
                .param("name", indexName)
                .query(String.class)
                .list();
        assertEquals(1, definitions.size(), () -> "l'index " + indexName + " est introuvable");
        return definitions.getFirst();
    }

    @Test
    void oneWorkoutInProgressPerAccount() {
        String definition = indexDefinition("one_workout_in_progress");
        assertTrue(definition.contains("(account_id) WHERE"), definition);
        assertTrue(indexDefinition("workouts_account_id_idx").endsWith("(account_id)"));
    }

    @Test
    void exercisesBelongToTheCatalogOrToAnAccount() {
        assertEquals(List.of("id", "name", "muscle_group", "owner_id"), columns("exercises"));

        List<String> uniques = jdbcClient.sql("""
                        SELECT conname || ' ' || pg_get_constraintdef(oid) FROM pg_constraint
                        WHERE conrelid = 'exercises'::regclass AND contype = 'u'
                        """)
                .query(String.class)
                .list();
        assertEquals(List.of("exercises_owner_id_name_key UNIQUE NULLS NOT DISTINCT (owner_id, name)"), uniques);
    }
}
