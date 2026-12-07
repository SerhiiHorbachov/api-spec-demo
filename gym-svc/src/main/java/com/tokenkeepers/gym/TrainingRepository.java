package com.tokenkeepers.gym;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TrainingRepository extends JpaRepository<TrainingEntity, UUID> {

    List<TrainingEntity> findByTrainerId(String trainerId);
}
