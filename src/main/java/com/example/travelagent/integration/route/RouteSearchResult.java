package com.example.travelagent.integration.route;

import java.time.LocalDateTime;
import java.util.List;

public record RouteSearchResult(
        boolean available,
        String source,
        String notice,
        LocalDateTime queriedAt,
        String transportMode,
        RoutePlace origin,
        RoutePlace destination,
        Long distanceMeters,
        Long durationSeconds,
        List<String> instructions
) {
    public RouteSearchResult {
        instructions = instructions == null ? List.of() : List.copyOf(instructions);
    }

    public static RouteSearchResult unavailable(String transportMode, String notice) {
        return new RouteSearchResult(false, "高德地图", notice, LocalDateTime.now(),
                transportMode, null, null, null, null, List.of());
    }
}
