package com.example.travelagent.ai;

import com.example.travelagent.integration.hotel.HotelSearchResult;
import com.example.travelagent.integration.place.PlaceSearchResult;
import com.example.travelagent.integration.railway.RoundTripTransportResult;
import com.example.travelagent.integration.route.PlaceholderRouteProvider;
import com.example.travelagent.integration.weather.PlaceholderWeatherProvider;
import com.example.travelagent.service.CoreBudgetCalculator;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.annotation.Tool;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TravelToolsTest {

    private final TravelTools tools = new TravelTools(
            new PlaceholderWeatherProvider(),
            (city, keyword) -> PlaceSearchResult.unavailable(city + " " + keyword, "测试中未调用美团 Skill"),
            new PlaceholderRouteProvider(),
            (origin, destination, departureDate, returnDate, travelers, seatType) ->
                    RoundTripTransportResult.unavailable("测试中未调用美团 Skill"),
            (city, checkInDate, checkOutDate, guests, rooms) ->
                    HotelSearchResult.unavailable("测试中未调用美团 Skill"),
            new CoreBudgetCalculator());

    @Test
    void exposesSixNamedToolsToSpringAi() {
        Set<String> names = Arrays.stream(TravelTools.class.getDeclaredMethods())
                .map(method -> method.getAnnotation(Tool.class))
                .filter(annotation -> annotation != null)
                .map(Tool::name)
                .collect(Collectors.toSet());

        assertThat(names).containsExactlyInAnyOrder(
                "get_weather", "search_places", "get_route",
                "search_round_trip_transport", "search_accommodation", "calculate_core_budget");
    }

    @Test
    void placeholderModeNeverPretendsDataIsRealtime() {
        var result = tools.getWeather("杭州", LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 3));

        assertThat(result.available()).isFalse();
        assertThat(result.notice()).contains("不得编造天气");
        assertThat(result.forecasts()).isEmpty();
    }

    @Test
    void rejectsInvalidWeatherDateRangeBeforeCallingProvider() {
        assertThatIllegalArgumentException().isThrownBy(() -> tools.getWeather(
                "杭州", LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 1)));
    }

    @Test
    void rejectsBlankCityBeforeCallingMeituanSkill() {
        assertThatIllegalArgumentException().isThrownBy(() -> tools.searchPlaces(" ", "自然风景"));
    }

    @Test
    void rejectsBlankCityBeforeCallingAmapRoute() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                tools.getRoute(" ", "西湖风景区", "灵隐寺", "transit"));
    }

    @Test
    void rejectsInvalidTravelerCountBeforeCallingMeituanSkill() {
        assertThatIllegalArgumentException().isThrownBy(() -> tools.searchRoundTripTransport(
                "上海", "杭州", LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 3), 0, "二等座"));
    }

    @Test
    void rejectsInvalidHotelDateRangeBeforeCallingMeituanSkill() {
        assertThatIllegalArgumentException().isThrownBy(() -> tools.searchAccommodation(
                "杭州", LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 3), 2, 1));
    }
}
