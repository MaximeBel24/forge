package com.maxime.forge.workout;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


public class WorkoutSessionTest {

    private final Exercise bench = new Exercise("Développé couché", MuscleGroup.CHEST);
    private final WorkoutSession session = new WorkoutSession(LocalDate.now(), SessionType.PUSH);
    private final SetEntry set = new SetEntry(bench, 8, 80, 8);

    @Test
    void startsInProgressAndEmpty() {
        assertAll(
                () -> assertEquals(SessionStatus.IN_PROGRESS, session.getStatus()),
                () -> assertTrue(session.getSets().isEmpty())
        );
    }

    @Test
    void addsSet() {
        session.addSet(set);
        assertEquals(List.of(set), session.getSets());
    }

    @Test
    void refusesSetOnceFinished() {
        session.finish();
        assertThrows(IllegalStateException.class, () -> session.addSet(set));
        assertTrue(session.getSets().isEmpty());
    }

    @Test
    void refusesToFinishTwice() {
        session.finish();
        assertThrows(IllegalStateException.class, session::finish);
    }

    @Test
    void computesTotalVolume() {
        SetEntry secondSet = new SetEntry(bench, 6, 85, 8);
        SetEntry thirdSet = new SetEntry(bench, 3, 90, 8);
        session.addSet(set);
        session.addSet(secondSet);
        session.addSet(thirdSet);

        assertEquals(1420.0, session.totalVolume(), 0.01);
    }

    @Test
    void returnedSetsCannotBeModified() {
        List<SetEntry> sets = session.getSets();
        assertThrows(UnsupportedOperationException.class, () -> sets.add(set));
    }

    @Test
    void refusesNullSet() {
        assertThrows(NullPointerException.class, () -> session.addSet(null));
        assertTrue(session.getSets().isEmpty());
    }
}
