package com.maxime.forge.workout;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public record SessionResponse(
        UUID id,
        LocalDate date,
        SessionType type,
        SessionStatus status,
        double totalVolume,
        List<SetResponse> sets
) {
    public static SessionResponse from(WorkoutSession session) {

        List<SetEntry> sets = session.getSets();
        List<SetResponse> setResponses = new ArrayList<>();

        for (int i = 0; i < sets.size(); i++) {
            SetEntry set = sets.get(i);
            setResponses.add(SetResponse.from(i + 1, set));
        }

        return new SessionResponse(
                session.getId(),
                session.getDate(),
                session.getType(),
                session.getStatus(),
                session.totalVolume(),
                setResponses
        );
    }
}
