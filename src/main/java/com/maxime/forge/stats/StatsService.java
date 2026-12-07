package com.maxime.forge.stats;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class StatsService {

    private final StatsRepository statsRepository;
    private final ExerciseService exerciseService;

    public StatsService(StatsRepository statsRepository, ExerciseService exerciseService) {
        this.statsRepository = Objects.requireNonNull(statsRepository, "statsRepository est obligatoire");
        this.exerciseService = Objects.requireNonNull(exerciseService, "exerciseService est obligatoire");
    }

    public List<WeeklyVolume> weeklyVolume(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
        }
        return statsRepository.weeklyVolume(from, to);
    }

    public ExerciseProgression progression(UUID exerciseId) {
        Exercise exercise = exerciseService.getExercise(exerciseId);
        return new ExerciseProgression(exercise.getId(), exercise.getName(), statsRepository.progression(exerciseId));
    }
}
