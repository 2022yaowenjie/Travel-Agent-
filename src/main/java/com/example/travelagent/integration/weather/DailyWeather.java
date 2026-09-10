package com.example.travelagent.integration.weather;

import java.time.LocalDate;

public record DailyWeather(
        LocalDate date,
        String dayWeather,
        String nightWeather,
        String dayTemperatureCelsius,
        String nightTemperatureCelsius,
        String dayWind,
        String nightWind,
        String dayWindPower,
        String nightWindPower
) {
}
