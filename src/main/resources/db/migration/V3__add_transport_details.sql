ALTER TABLE travel_plan
    ADD COLUMN transport_details_json JSON NULL AFTER validation_message;
