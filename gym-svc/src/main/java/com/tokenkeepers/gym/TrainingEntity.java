package com.tokenkeepers.gym;

import com.tokenkeepers.gym.api.model.ActionDto;         // GENERATED server enum
import com.tokenkeepers.gym.api.model.TrainingTypeDto;   // GENERATED server enum
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One row in the `trainings` table. The schema itself is owned by Flyway (db/migration/V1__create_trainings.sql);
 * Hibernate only validates that this class matches it (ddl-auto=validate).
 *
 * Trade-off: the enum columns reuse the GENERATED enums, so there is no hand-written copy to keep in sync.
 * The price is that a contract change (renaming an enum value) silently changes what we write to the DB.
 */
@Entity
@Table(name = "trainings")
public class TrainingEntity {

    @Id
    private UUID id;   // assigned by us, not by the DB: we know the id before the insert

    @Column(name = "trainer_id", nullable = false)
    private String trainerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "training_type", nullable = false)
    private TrainingTypeDto trainingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false)
    private ActionDto action;

    @Column(name = "training_at", nullable = false)
    private OffsetDateTime trainingAt;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /** Filled by the DB default (now()) */
    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected TrainingEntity() {
        // for JPA
    }

    public TrainingEntity(UUID id, String trainerId, TrainingTypeDto trainingType, ActionDto action,
                          OffsetDateTime trainingAt, int durationMinutes) {
        this.id = id;
        this.trainerId = trainerId;
        this.trainingType = trainingType;
        this.action = action;
        this.trainingAt = trainingAt;
        this.durationMinutes = durationMinutes;
    }

    public UUID getId() { return id; }
    public String getTrainerId() { return trainerId; }
    public TrainingTypeDto getTrainingType() { return trainingType; }
    public ActionDto getAction() { return action; }
    public OffsetDateTime getTrainingAt() { return trainingAt; }
    public int getDurationMinutes() { return durationMinutes; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
