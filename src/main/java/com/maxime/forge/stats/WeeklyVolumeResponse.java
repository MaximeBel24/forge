package com.maxime.forge.stats;

import java.util.List;

public record WeeklyVolumeResponse(
        List<WeeklyVolume> weeks
) {
}
