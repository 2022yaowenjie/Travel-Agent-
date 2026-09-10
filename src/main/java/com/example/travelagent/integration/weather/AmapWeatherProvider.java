package com.example.travelagent.integration.weather;

import com.example.travelagent.integration.amap.AmapClient;
import com.example.travelagent.integration.amap.AmapProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static com.example.travelagent.integration.amap.AmapResponseSupport.flexibleText;
import static com.example.travelagent.integration.amap.AmapResponseSupport.requireSuccess;

@Service
@ConditionalOnProperty(prefix = "travel.weather", name = "mode", havingValue = "amap")
public class AmapWeatherProvider implements WeatherProvider {

    private final AmapClient amapClient;
    private final AmapProperties properties;

    public AmapWeatherProvider(AmapClient amapClient, AmapProperties properties) {
        this.amapClient = amapClient;
        this.properties = properties;
    }

    @Override
    public WeatherSearchResult forecast(String city, LocalDate startDate, LocalDate endDate) {
        if (!properties.configured()) {
            return WeatherSearchResult.unavailable(city,
                    "尚未配置高德Web服务Key，请在application-local.yml的amap.key中填写。");
        }

        try {
            District district = resolveDistrict(city);
            JsonNode response = amapClient.weather(properties.key(), district.adCode(), "all");
            requireSuccess(response, "高德天气查询");
            JsonNode forecastsNode = response.path("forecasts");
            if (!forecastsNode.isArray() || forecastsNode.isEmpty()) {
                return WeatherSearchResult.unavailable(city, "高德没有返回天气预报，不得编造天气。");
            }

            JsonNode forecast = forecastsNode.get(0);
            List<DailyWeather> days = parseDays(forecast.path("casts"), startDate, endDate);
            if (days.isEmpty()) {
                return WeatherSearchResult.unavailable(city,
                        "请求日期不在高德当前短期预报范围内；临近出发时再查询，不得编造远期天气。");
            }
            long requestedDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
            String notice = days.size() == requestedDays
                    ? "天气来自高德短期预报，请以reportTime和临近出发时的再次查询为准。"
                    : "高德只返回了请求日期范围中的部分短期预报，其余日期不得编造。";
            return new WeatherSearchResult(true, "高德地图天气", notice, LocalDateTime.now(),
                    forecast.path("city").asText(city), district.adCode(),
                    forecast.path("reporttime").asText(), days);
        } catch (RuntimeException ex) {
            return WeatherSearchResult.unavailable(city, safeFailure(ex));
        }
    }

    private District resolveDistrict(String city) {
        JsonNode response = amapClient.searchDistrict(properties.key(), city, 0, "base");
        requireSuccess(response, "高德行政区查询");
        JsonNode districts = response.path("districts");
        if (!districts.isArray() || districts.isEmpty()) {
            throw new IllegalStateException("高德未找到城市：“" + city + "”");
        }
        JsonNode district = districts.get(0);
        String adCode = district.path("adcode").asText();
        if (adCode.isBlank()) throw new IllegalStateException("高德没有返回城市adcode：“" + city + "”");
        return new District(district.path("name").asText(city), adCode,
                flexibleText(district.path("citycode")));
    }

    private List<DailyWeather> parseDays(JsonNode casts, LocalDate startDate, LocalDate endDate) {
        if (!casts.isArray()) return List.of();
        List<DailyWeather> result = new ArrayList<>();
        for (JsonNode cast : casts) {
            try {
                LocalDate date = LocalDate.parse(cast.path("date").asText());
                if (date.isBefore(startDate) || date.isAfter(endDate)) continue;
                result.add(new DailyWeather(date, cast.path("dayweather").asText(),
                        cast.path("nightweather").asText(), cast.path("daytemp").asText(),
                        cast.path("nighttemp").asText(), cast.path("daywind").asText(),
                        cast.path("nightwind").asText(), cast.path("daypower").asText(),
                        cast.path("nightpower").asText()));
            } catch (DateTimeParseException ignored) {
                // 忽略高德返回中无法解析日期的单条数据。
            }
        }
        return List.copyOf(result);
    }

    private String safeFailure(RuntimeException ex) {
        if (ex instanceof IllegalStateException) {
            return ex.getMessage() + "；不得编造天气。";
        }
        return "高德天气服务调用失败（" + ex.getClass().getSimpleName()
                + "），请检查Key、额度或网络；不得编造天气。";
    }

    private record District(String name, String adCode, String cityCode) {
    }
}
