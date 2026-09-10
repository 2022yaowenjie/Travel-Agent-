ALTER TABLE travel_plan_item
    ADD COLUMN cost_category VARCHAR(32) NOT NULL DEFAULT 'EXCLUDED' AFTER estimated_cost;

UPDATE travel_plan_item
SET cost_category = CASE
    WHEN title LIKE '%住宿%' OR title LIKE '%酒店%' THEN 'ACCOMMODATION'
    WHEN title LIKE '%去程%' THEN 'OUTBOUND_TRANSPORT'
    WHEN title LIKE '%返程%' THEN 'RETURN_TRANSPORT'
    ELSE 'EXCLUDED'
END;
