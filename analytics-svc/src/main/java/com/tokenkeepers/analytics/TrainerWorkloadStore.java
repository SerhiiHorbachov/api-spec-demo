package com.tokenkeepers.analytics;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

/**
 * In-memory storage: total training minutes per trainer per month.
 * Months are calculated in UTC, so every caller gets the same answer.
 */
@Component
public class TrainerWorkloadStore {

    public record TrainerMonth(String trainerId, YearMonth month) {}

    private final Map<TrainerMonth, Integer> totals = new HashMap<>();

    public static TrainerMonth keyFor(String trainerId, OffsetDateTime datetime) {
        YearMonth month = YearMonth.from(datetime.withOffsetSameInstant(ZoneOffset.UTC));
        return new TrainerMonth(trainerId, month);
    }

    public synchronized int add(TrainerMonth key, int minutes) {
        return totals.merge(key, minutes, Integer::sum);
    }

    public synchronized int remove(TrainerMonth key, int minutes) {
        int current = totals.getOrDefault(key, 0);
        if (minutes > current) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INSUFFICIENT_MINUTES",
                    "Cannot remove %d minutes: trainer %s has only %d minutes in %s"
                            .formatted(minutes, key.trainerId(), current, key.month()));
        }
        int updated = current - minutes;
        totals.put(key, updated);
        return updated;
    }
}
