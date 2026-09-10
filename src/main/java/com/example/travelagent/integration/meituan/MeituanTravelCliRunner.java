package com.example.travelagent.integration.meituan;

import java.time.Duration;
import java.util.List;
import java.util.Map;

interface MeituanTravelCliRunner {

    MeituanCliExecution run(
            List<String> command,
            Map<String, String> environment,
            Duration timeout,
            int maxOutputCharacters
    );
}
