package com.maxime.forge.stats;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = Objects.requireNonNull(statsService, "statsService est obligatoire");
    }

    @GetMapping("/weekly-volume")
    public WeeklyVolumeResponse weeklyVolume(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return new WeeklyVolumeResponse(statsService.weeklyVolume(from, to));
    }

    @GetMapping("/exercises/{exerciseId}/progression")
    public ExerciseProgression progression(@PathVariable UUID exerciseId) {
        return statsService.progression(exerciseId);
    }
}
