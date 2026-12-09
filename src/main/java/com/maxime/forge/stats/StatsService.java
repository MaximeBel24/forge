package com.maxime.forge.stats;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final StatsRepository statsRepository;
    private final ExerciseService exerciseService;

    public List<WeeklyVolume> weeklyVolume(UUID accountId, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
        }
        return statsRepository.weeklyVolume(accountId, from, to);
    }

    public ExerciseProgression progression(UUID accountId, UUID exerciseId) {
        Exercise exercise = exerciseService.getExercise(accountId, exerciseId);
        return new ExerciseProgression(exercise.getId(), exercise.getName(), statsRepository.progression(accountId, exerciseId));
    }
}
