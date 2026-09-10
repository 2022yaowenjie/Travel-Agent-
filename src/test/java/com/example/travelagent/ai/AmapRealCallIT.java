package com.example.travelagent.ai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("local")
class AmapRealCallIT {

    @Autowired
    private TravelTools travelTools;

    @Test
    void testRealAmapWeatherAndRoute() {
        // 使用当前日期，避免超出高德短期天气预报范围
        LocalDate today = LocalDate.now();

        var weather = travelTools.getWeather(
                "杭州",
                today,
                today.plusDays(2)
        );

        System.out.println("========== 天气查询结果 ==========");
        System.out.println(weather);

        var route = travelTools.getRoute(
                "杭州",
                "西湖风景区",
                "灵隐寺",
                "transit"
        );

        System.out.println("========== 路线查询结果 ==========");
        System.out.println(route);

        assertTrue(weather.available(),
                "天气查询失败：" + weather.notice());

        assertTrue(route.available(),
                "路线查询失败：" + route.notice());
    }
}