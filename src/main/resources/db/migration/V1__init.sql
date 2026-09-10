CREATE TABLE travel_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    version_no INT NOT NULL DEFAULT 1,
    constraints_json JSON NOT NULL,
    summary VARCHAR(1000),
    total_estimated_cost DECIMAL(12, 2),
    validation_message VARCHAR(2000),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_travel_plan_session (session_id),
    INDEX idx_travel_plan_updated (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE travel_plan_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plan_id BIGINT NOT NULL,
    day_number INT NOT NULL,
    start_time TIME,
    end_time TIME,
    title VARCHAR(255) NOT NULL,
    location VARCHAR(255),
    description VARCHAR(1000),
    estimated_cost DECIMAL(12, 2) NOT NULL DEFAULT 0,
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_plan_item_plan FOREIGN KEY (plan_id) REFERENCES travel_plan(id) ON DELETE CASCADE,
    INDEX idx_plan_item_day (plan_id, day_number, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE conversation_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id VARCHAR(64) NOT NULL,
    plan_id BIGINT,
    role VARCHAR(16) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_message_plan FOREIGN KEY (plan_id) REFERENCES travel_plan(id) ON DELETE SET NULL,
    INDEX idx_message_session_time (session_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
