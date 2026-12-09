package com.maxime.forge.workout;

import com.maxime.forge.common.NotFoundException;
import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


public class WorkoutTest {

    private final Exercise bench = Exercise.inCatalog("Développé couché", MuscleGroup.CHEST);
    private final Workout workout = new Workout(UUID.randomUUID(), LocalDate.now(), WorkoutType.PUSH);
    private final SetEntry set = new SetEntry(bench, 8, 80, 8);

    @Test
    void startsInProgressAndEmpty() {
        assertAll(
                () -> assertEquals(WorkoutStatus.IN_PROGRESS, workout.getStatus()),
                () -> assertTrue(workout.getSets().isEmpty())
        );
    }

    @Test
    void addsSet() {
        workout.addSet(set);
        assertEquals(List.of(set), workout.getSets());
    }

    @Test
    void refusesSetOnceFinished() {
        workout.addSet(set);
        workout.finish();
        assertThrows(IllegalStateException.class, () -> workout.addSet(set));
        assertEquals(1, workout.getSets().size());
    }

    @Test
    void refusesToFinishTwice() {
        workout.addSet(set);
        workout.finish();
        assertThrows(IllegalStateException.class, workout::finish);
    }

    @Test
    void computesTotalVolume() {
        SetEntry secondSet = new SetEntry(bench, 6, 85, 8);
        SetEntry thirdSet = new SetEntry(bench, 3, 90, 8);
        workout.addSet(set);
        workout.addSet(secondSet);
        workout.addSet(thirdSet);

        assertEquals(1420.0, workout.totalVolume(), 0.01);
    }

    @Test
    void returnedSetsCannotBeModified() {
        List<SetEntry> sets = workout.getSets();
        assertThrows(UnsupportedOperationException.class, () -> sets.add(set));
    }

    @Test
    void refusesNullSet() {
        assertThrows(NullPointerException.class, () -> workout.addSet(null));
        assertTrue(workout.getSets().isEmpty());
    }

    @Test
    void refusesToFinishWithoutAnySet() {
        assertThrows(IllegalStateException.class, workout::finish);
        assertEquals(WorkoutStatus.IN_PROGRESS, workout.getStatus());
    }

    @Test
    void replacesOneSet() {
        SetEntry corrected = new SetEntry(bench, 6, 82.5, 8);
        workout.addSet(set);
        workout.addSet(new SetEntry(bench, 6, 85, 8));

        workout.replaceSet(1, corrected);

        assertEquals(corrected, workout.getSets().get(0));
        assertEquals(2, workout.getSets().size());
    }

    @Test
    void removesOneSet() {
        SetEntry secondSet = new SetEntry(bench, 6, 85, 8);
        workout.addSet(set);
        workout.addSet(secondSet);

        workout.removeSet(1);

        assertEquals(List.of(secondSet), workout.getSets());      // la deuxième est devenue la première
    }

    @Test
    void refusesUnknownSetNumber() {
        workout.addSet(set);

        assertThrows(NotFoundException.class, () -> workout.removeSet(0));
        assertThrows(NotFoundException.class, () -> workout.removeSet(2));
        assertThrows(NotFoundException.class, () -> workout.replaceSet(2, set));
    }

    @Test
    void refusesToChangeSetsOnceFinished() {
        workout.addSet(set);
        workout.finish();

        assertThrows(IllegalStateException.class, () -> workout.removeSet(1));
        assertThrows(IllegalStateException.class, () -> workout.replaceSet(1, set));
        assertEquals(List.of(set), workout.getSets());
    }
}
