package com.tokenkeepers.gym;

import com.tokenkeepers.gym.api.model.TrainingTypeDto;   // GENERATED enum from gym-api.yaml

import java.util.EnumMap;
import java.util.Map;

/** Hardcoded duration of each training type, in minutes. */
public final class TrainingDurations {

    private static final Map<TrainingTypeDto, Integer> MINUTES = new EnumMap<>(Map.of(
            TrainingTypeDto.YOGA, 60,
            TrainingTypeDto.BJJ, 90,
            TrainingTypeDto.UPPER_BODY, 45,
            TrainingTypeDto.LOWER_BODY, 50,
            TrainingTypeDto.CORE, 30
    ));

    private TrainingDurations() {}

    public static int minutesFor(TrainingTypeDto type) {
        Integer minutes = MINUTES.get(type);
        if (minutes == null) {
            // Happens if a new contract version adds a TrainingType and nobody updates this map -> 500
            throw new IllegalStateException("No duration configured for " + type);
        }
        return minutes;
    }
}
