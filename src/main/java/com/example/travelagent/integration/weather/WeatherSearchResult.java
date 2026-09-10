package com.example.travelagent.integration.weather;

import java.time.LocalDateTime;
import java.util.List;

public record WeatherSearchResult(
        boolean available,
        String source,
        String notice,
        LocalDateTime queriedAt,
        String city,
        String adCode,
        String reportTime,
        List<DailyWeather> forecasts
) {
    public WeatherSearchResult {
        forecasts = forecasts == null ? List.of() : List.copyOf(forecasts);
    }

    public static WeatherSearchResult unavailable(String city, String notice) {
        return new WeatherSearchResult(false, "高德地图天气", notice, LocalDateTime.now(),
                city, null, null, List.of());
    }
}
