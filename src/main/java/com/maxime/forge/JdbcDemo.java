package com.maxime.forge;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class JdbcDemo {

    private static final UUID SESSION_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    public static void main(String[] args) throws SQLException {
        final String url = "jdbc:postgresql://localhost:5432/" + requiredEnv("POSTGRES_DB");
        final String user = requiredEnv("POSTGRES_USER");
        final String password = requiredEnv("POSTGRES_PASSWORD");

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            System.out.println("Connecté à PostgreSQL " + connection.getMetaData().getDatabaseProductVersion());

            String exercisesSql = """
                    SELECT id, name, muscle_group
                    FROM exercises
                    ORDER BY name
                    """;

            try (PreparedStatement statement = connection.prepareStatement(exercisesSql)) {

                try (ResultSet rows = statement.executeQuery()) {
                    
                    while (rows.next()) {
//                        question 4b
                        String name = rows.getString("name");
                        String muscleGroup = rows.getString("muscle_group");
                        System.out.println(name + " (" + muscleGroup + ")");

                        // question 5
//                        UUID id = rows.getObject("id", UUID.class);
//                        String name = rows.getString("name");
//                        String muscleGrouptext = rows.getString("muscle_group");
//                        MuscleGroup muscleGroupEnum = MuscleGroup.valueOf(muscleGrouptext);
//
//                        Exercise exercise = new Exercise(name, muscleGroupEnum);
//
//                        System.out.println(name + " (" + exercise.getMuscleGroup() + ")");
//                        System.out.println("id en base : " + id);
//                        System.out.println("id de l'objet : " + exercise.getId());
//                        System.out.println("identiques ? : " + id.equals(exercise.getId()));


                    }
                }
            }

            String setsSql = """
                    SELECT s.set_number, e.name, s.reps, s.weight_kg, s.rpe
                    FROM set_entries s
                    JOIN exercises e ON e.id = s.exercise_id 
                    WHERE s.session_id = ?
                    ORDER BY s.set_number
                    """;

            try (PreparedStatement statement = connection.prepareStatement(setsSql)) {
                statement.setObject(1, SESSION_ID);

                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        int setNumber = rows.getInt("set_number");
                        String name = rows.getString("name");
                        int reps = rows.getInt("reps");
                        BigDecimal weightKg = rows.getBigDecimal("weight_kg");
                        BigDecimal rpe = rows.getBigDecimal("rpe");
                        System.out.printf("Série %d : %s, %s kg × %d @%s%n", setNumber, name, weightKg, reps, rpe);
                    }
                }

            }

            String bestOneRepMaxSql = """
                    SELECT e.name,
                           ROUND(MAX(CASE WHEN s.reps = 1 THEN s.weight_kg ELSE s.weight_kg * (1 + s.reps / 30.0) END), 2) AS one_rep_max
                    FROM set_entries s
                             JOIN exercises e ON e.id = s.exercise_id
                    GROUP BY e.name
                    ORDER BY e.name
                    """;

            try (PreparedStatement statement = connection.prepareStatement(bestOneRepMaxSql)) {
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        String name = rows.getString("name");
                        BigDecimal oneRepMax = rows.getBigDecimal("one_rep_max");
                        System.out.printf("Meilleur 1RM, %s : %s kg %n", name, oneRepMax);
                    }
                }
            }
        }
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variable d'environnement manquante : " + name);
        }
        return value;
    }
}
