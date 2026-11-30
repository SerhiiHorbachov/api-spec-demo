package com.tokenkeepers.analytics;

import com.tokenkeepers.analytics.api.TrainingLogsApi;                   // GENERATED from analytics-api.yaml
import com.tokenkeepers.analytics.api.model.LogTrainingRequestDto;          // GENERATED
import com.tokenkeepers.analytics.api.model.TrainerMonthlySummaryDto;       // GENERATED
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * No @PostMapping, no path, no validation code here: all of it comes from the
 * generated TrainingLogsApi interface. Invalid requests never reach this method.
 */
@RestController
public class TrainingLogController implements TrainingLogsApi {

    private final TrainerWorkloadStore store;
    private final boolean maintenanceMode;

    public TrainingLogController(TrainerWorkloadStore store,
                                 @Value("${analytics.maintenance-mode:false}") boolean maintenanceMode) {
        this.store = store;
        this.maintenanceMode = maintenanceMode;
    }

    @Override
    public ResponseEntity<TrainerMonthlySummaryDto> logTraining(LogTrainingRequestDto request) {
        if (maintenanceMode) {
            // Demo switch: start with --analytics.maintenance-mode=true to see 503 end to end
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MAINTENANCE",
                    "analytics-svc is in maintenance mode");
        }

        TrainerWorkloadStore.TrainerMonth key =
                TrainerWorkloadStore.keyFor(request.getTrainerId(), request.getDatetime());

        int total = switch (request.getAction()) {
            case ADD -> store.add(key, request.getDuration());
            case REMOVE -> store.remove(key, request.getDuration());
        };

        return ResponseEntity.ok(new TrainerMonthlySummaryDto()
                .trainerId(key.trainerId())
                .year(key.month().getYear())
                .month(key.month().getMonthValue())
                .totalMinutes(total));
    }
}
