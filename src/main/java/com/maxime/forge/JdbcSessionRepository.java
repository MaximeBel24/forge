package com.maxime.forge;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class JdbcSessionRepository implements SessionRepository{

    private final ConnectionFactory connections;

    public JdbcSessionRepository(ConnectionFactory connections) {
        this.connections = Objects.requireNonNull(connections, "connections est obligatoire");
    }


    @Override
    public void save(WorkoutSession session) {

    }

    @Override
    public Optional<WorkoutSession> findById(UUID sessionId) {
        return Optional.empty();
    }

    @Override
    public List<WorkoutSession> findAll() {
        return List.of();
    }

    private WorkoutSession toSession(ResultSet rows) throws SQLException {
        UUID id = rows.getObject("id", UUID.class);
        LocalDate date = rows.getObject("date", LocalDate.class);
        String typeText = rows.getString("session_type");
        SessionType sessionType = SessionType.valueOf(typeText);
        String statusText = rows.getString("session_status");
        SessionStatus sessionStatus = SessionStatus.valueOf(statusText);
        List<SetEntry> sets = new ArrayList<>();
        while (rows.next()) {
            Exercise exercise = new Exercise()
            sets.add()
        }

        return new WorkoutSession(id, date, sessionType, sessionStatus, );
    }
}
