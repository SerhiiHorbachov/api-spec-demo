CREATE TABLE trainings (
    id               UUID         PRIMARY KEY,
    trainer_id       VARCHAR(255) NOT NULL,
    training_type    VARCHAR(32)  NOT NULL,
    action           VARCHAR(16)  NOT NULL,
    training_at      TIMESTAMPTZ  NOT NULL,
    duration_minutes INTEGER      NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_trainings_trainer_id ON trainings (trainer_id);
