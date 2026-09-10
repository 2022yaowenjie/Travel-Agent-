package com.example.travelagent.integration.weather;

import java.time.LocalDate;

public interface WeatherProvider {

    WeatherSearchResult forecast(String city, LocalDate startDate, LocalDate endDate);
}
