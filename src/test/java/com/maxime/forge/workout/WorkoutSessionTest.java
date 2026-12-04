package com.maxime.forge.workout;

import com.maxime.forge.common.NotFoundException;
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
        session.addSet(set);
        session.finish();
        assertThrows(IllegalStateException.class, () -> session.addSet(set));
        assertEquals(1, session.getSets().size());
    }

    @Test
    void refusesToFinishTwice() {
        session.addSet(set);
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

    @Test
    void refusesToFinishWithoutAnySet() {
        assertThrows(IllegalStateException.class, session::finish);
        assertEquals(SessionStatus.IN_PROGRESS, session.getStatus());
    }

    @Test
    void replacesOneSet() {
        SetEntry corrected = new SetEntry(bench, 6, 82.5, 8);
        session.addSet(set);
        session.addSet(new SetEntry(bench, 6, 85, 8));

        session.replaceSet(1, corrected);

        assertEquals(corrected, session.getSets().get(0));
        assertEquals(2, session.getSets().size());
    }

    @Test
    void removesOneSet() {
        SetEntry secondSet = new SetEntry(bench, 6, 85, 8);
        session.addSet(set);
        session.addSet(secondSet);

        session.removeSet(1);

        assertEquals(List.of(secondSet), session.getSets());      // la deuxième est devenue la première
    }

    @Test
    void refusesUnknownSetNumber() {
        session.addSet(set);

        assertThrows(NotFoundException.class, () -> session.removeSet(0));
        assertThrows(NotFoundException.class, () -> session.removeSet(2));
        assertThrows(NotFoundException.class, () -> session.replaceSet(2, set));
    }

    @Test
    void refusesToChangeSetsOnceFinished() {
        session.addSet(set);
        session.finish();

        assertThrows(IllegalStateException.class, () -> session.removeSet(1));
        assertThrows(IllegalStateException.class, () -> session.replaceSet(1, set));
        assertEquals(List.of(set), session.getSets());
    }
}
