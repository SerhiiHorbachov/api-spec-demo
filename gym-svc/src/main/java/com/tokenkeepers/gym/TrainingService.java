package com.tokenkeepers.gym;

import com.tokenkeepers.gym.api.model.CreateTrainingRequestDto;              // GENERATED server model
import com.tokenkeepers.gym.client.analytics.model.LogTrainingRequestDto;   // GENERATED client model
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Stores the training and reports it to analytics-svc, all-or-nothing:
 * if analytics-svc rejects the training, is down or times out, AnalyticsGateway throws ApiException
 * (a RuntimeException) and the insert is rolled back. Nothing is stored that analytics does not know about.
 *
 * Talking point: this keeps a DB transaction (and connection) open during a remote HTTP call.
 * Fine for a demo; in production you would usually commit first and deliver the event reliably
 * (transactional outbox) instead of coupling the two.
 */
@Service
public class TrainingService {

    private final TrainingRepository trainingRepository;
    private final AnalyticsGateway analyticsGateway;

    public TrainingService(TrainingRepository trainingRepository, AnalyticsGateway analyticsGateway) {
        this.trainingRepository = trainingRepository;
        this.analyticsGateway = analyticsGateway;
    }

    @Transactional
    public TrainingEntity createTraining(CreateTrainingRequestDto request) {
        int duration = TrainingDurations.minutesFor(request.getTrainingType());

        // saveAndFlush: DB errors (constraints, schema) surface BEFORE we call analytics-svc
        TrainingEntity saved = trainingRepository.saveAndFlush(new TrainingEntity(
                UUID.randomUUID(),
                request.getTrainerId(),
                request.getTrainingType(),
                request.getAction(),
                request.getDatetime(),
                duration));

        analyticsGateway.logTraining(new LogTrainingRequestDto()   // throws ApiException -> rollback
                .trainerId(saved.getTrainerId())
                .action(toAnalyticsAction(saved.getAction()))
                .datetime(saved.getTrainingAt())
                .duration(duration));

        return saved;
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
