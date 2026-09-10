package com.example.travelagent.integration.weather;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@ConditionalOnProperty(prefix = "travel.weather", name = "mode",
        havingValue = "placeholder", matchIfMissing = true)
public class PlaceholderWeatherProvider implements WeatherProvider {

    @Override
    public WeatherSearchResult forecast(String city, LocalDate startDate, LocalDate endDate) {
        return WeatherSearchResult.unavailable(city,
                "高德天气查询尚未启用，请配置Web服务Key；不得编造天气。");
    }
}
