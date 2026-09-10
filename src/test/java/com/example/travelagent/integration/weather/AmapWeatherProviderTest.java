package com.example.travelagent.integration.weather;

import com.example.travelagent.integration.amap.AmapClient;
import com.example.travelagent.integration.amap.AmapProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AmapWeatherProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void resolvesAdCodeAndFiltersForecastToRequestedDates() throws Exception {
        AmapClient client = mock(AmapClient.class);
        when(client.searchDistrict(anyString(), anyString(), anyInt(), anyString()))
                .thenReturn(objectMapper.readTree("""
                        {"status":"1","districts":[{"name":"杭州市","adcode":"330100","citycode":"0571"}]}
                        """));
        when(client.weather(anyString(), anyString(), anyString()))
                .thenReturn(objectMapper.readTree("""
                        {"status":"1","forecasts":[{"city":"杭州市","reporttime":"2026-09-03 18:00:00",
                        "casts":[
                          {"date":"2026-09-03","dayweather":"晴","nightweather":"多云","daytemp":"31",
                           "nighttemp":"24","daywind":"东","nightwind":"东","daypower":"3","nightpower":"3"},
                          {"date":"2026-09-04","dayweather":"小雨","nightweather":"阴","daytemp":"29",
                           "nighttemp":"23","daywind":"北","nightwind":"北","daypower":"3","nightpower":"3"}
                        ]}]}
                        """));

        var result = new AmapWeatherProvider(client,
                new AmapProperties("https://restapi.amap.com", "test-key"))
                .forecast("杭州", LocalDate.of(2026, 9, 4), LocalDate.of(2026, 9, 4));

        assertThat(result.available()).isTrue();
        assertThat(result.adCode()).isEqualTo("330100");
        assertThat(result.forecasts()).singleElement()
                .extracting(DailyWeather::dayWeather).isEqualTo("小雨");
    }
}
