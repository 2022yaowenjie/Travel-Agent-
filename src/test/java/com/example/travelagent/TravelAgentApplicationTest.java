package com.example.travelagent;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.flyway.enabled=false",
                "spring.datasource.hikari.initialization-fail-timeout=-1",
                "spring.ai.model.chat=none",
                "travel.ai.enabled=false"
        })
class TravelAgentApplicationTest {

    @Test
    void contextLoadsWithoutAiKey() {
    }
}
