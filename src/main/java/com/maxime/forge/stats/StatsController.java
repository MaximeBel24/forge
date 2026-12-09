package com.maxime.forge.stats;

import com.maxime.forge.security.CurrentAccountId;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/weekly-volume")
    public WeeklyVolumeResponse weeklyVolume(@CurrentAccountId UUID accountId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return new WeeklyVolumeResponse(statsService.weeklyVolume(accountId, from, to));
    }

    @GetMapping("/exercises/{exerciseId}/progression")
    public ExerciseProgression progression(@CurrentAccountId UUID accountId,
                                           @PathVariable UUID exerciseId) {
        return statsService.progression(accountId, exerciseId);
    }
}
