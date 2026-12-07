package com.tokenkeepers.gym;

import com.tokenkeepers.gym.api.TrainingsApi;                          // GENERATED server interface (spring-boot)
import com.tokenkeepers.gym.api.model.CreateTrainingRequestDto;        // GENERATED server model
import com.tokenkeepers.gym.api.model.TrainingResponseDto;             // GENERATED server model
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements the generated TrainingsApi: path, HTTP method and validation come from gym-api.yaml.
 * Invalid requests (missing fields, bad enum, bad date) are rejected with 400 before reaching this method.
 */
@RestController
public class TrainingController implements TrainingsApi {

    private final TrainingService trainingService;

    public TrainingController(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @Override
    public ResponseEntity<TrainingResponseDto> createTraining(CreateTrainingRequestDto request) {
        TrainingEntity training = trainingService.createTraining(request);

        return ResponseEntity.ok(new TrainingResponseDto()
                .trainingId(training.getId())
                .trainerId(training.getTrainerId())
                .trainingType(training.getTrainingType())
                .action(training.getAction())
                .datetime(training.getTrainingAt())
                .durationMinutes(training.getDurationMinutes()));
    }
}
