package com.tokenkeepers.gym;

import com.tokenkeepers.gym.api.TrainingsApi;                          // GENERATED server interface (spring-boot)
import com.tokenkeepers.gym.api.model.CreateTrainingRequestDto;        // GENERATED server model
import com.tokenkeepers.gym.api.model.TrainingResponseDto;             // GENERATED server model
import com.tokenkeepers.gym.client.analytics.model.LogTrainingRequestDto;   // GENERATED client model
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Implements the generated TrainingsApi: path, HTTP method and validation come from gym-api.yaml.
 * Invalid requests (missing fields, bad enum, bad date) are rejected with 400 before reaching this method.
 */
@RestController
public class TrainingController implements TrainingsApi {

    private final AnalyticsGateway analyticsGateway;

    public TrainingController(AnalyticsGateway analyticsGateway) {
        this.analyticsGateway = analyticsGateway;
    }

    @Override
    public ResponseEntity<TrainingResponseDto> createTraining(CreateTrainingRequestDto request) {
        int duration = TrainingDurations.minutesFor(request.getTrainingType());

        analyticsGateway.logTraining(new LogTrainingRequestDto()
                .trainerId(request.getTrainerId())
                .action(toAnalyticsAction(request.getAction()))
                .datetime(request.getDatetime())
                .duration(duration));

        return ResponseEntity.ok(new TrainingResponseDto()
                .trainingId(UUID.randomUUID())
                .trainerId(request.getTrainerId())
                .trainingType(request.getTrainingType())
                .action(request.getAction())
                .datetime(request.getDatetime())
                .durationMinutes(duration));
    }

    /**
     * Both enums come from the same `Action` schema in common.yaml, but they are two
     * different Java types (server side vs. client side). We share the contract, not the classes.
     */
    private static com.tokenkeepers.gym.client.analytics.model.ActionDto toAnalyticsAction(
            com.tokenkeepers.gym.api.model.ActionDto action) {
        return com.tokenkeepers.gym.client.analytics.model.ActionDto.fromValue(action.getValue());
    }
}
